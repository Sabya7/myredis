# myredis High-Level Design (HLD)

**Version:** 1.0  
**Date:** 2026-02-10  
**Status:** Draft – aligned with `REQ.md` v1.0

---

## 1. Introduction

### 1.1 Purpose

This High-Level Design (HLD) describes how **myredis** will be structured and how its major components will work together to satisfy the requirements defined in `REQ.md`.  
The document is **technology-agnostic**: it does not prescribe any specific programming language, framework, or OS, but does make concrete architectural decisions (e.g., process model, core data structures, persistence strategy) so that an implementation team can proceed with a consistent design.

### 1.2 Design Goals (from REQ)

- High performance in-memory key-value data store with rich data structures.
- Clear, predictable behavior and semantics (consistent with Redis where applicable).
- Simple to deploy and operate as a single-server process, with optional replication.
- Extensible architecture for future features (cluster, modules, AI, etc.).
- Strong observability: logging, metrics, introspection commands.

---

## 2. Architecture Overview

### 2.1 Top-Level View

At a high level, **myredis** is a single long-running server process exposing a TCP-based RESP protocol interface. The server contains a **core event loop** that:

1. Accepts and manages client connections.
2. Parses incoming RESP messages into commands.
3. Dispatches validated commands to a **command execution layer**.
4. Mutates or reads in-memory data structures stored in a **data engine**.
5. Integrates with **persistence**, **replication**, **expiration**, and **eviction** subsystems.
6. Emits logs and metrics via an **observability layer**.

Conceptually (described, not drawn):

- `Client(s)` ⇄ `Network/Protocol Layer` ⇄ `Command Dispatcher` ⇄ `Data Engine`
                                   ⇅
                         `Persistence Engine`
                         `Replication Engine`
                         `Expiration & Eviction`
                         `Observability`

### 2.2 Process & Concurrency Model

**Chosen model** (aligned with Redis-style simplicity):

- **Single logical process** hosting:
  - One **core thread** that owns and mutates all in-memory data structures.
  - Optional auxiliary threads for:
    - Persistence (snapshot writing, AOF rewrite).
    - Replication I/O (streaming to replicas).
    - Background tasks (optional; can also be integrated into event loop).

### 2.2.1 Rationale

- A single mutable owner for the data engine guarantees:
  - **Atomicity of commands** (FR-3.9).
  - Simplified locking (no locks in the hot path).
  - Easier reasoning about consistency and crash behavior.
- Auxiliary threads handle I/O-heavy tasks (snapshot writes, AOF rewrite, replication) without blocking the main event loop.

### 2.2.2 Command Execution Semantics

- Each client command is processed **to completion** by the main thread before the next command that touches the same data runs.
- There is **no interleaving** of modifications within a single command, ensuring atomicity for all single-key commands and most multi-key commands (barring explicit multi-node features, which are out of scope in v1).

---

## 3. Component Design

### 3.1 Network & Protocol Layer

#### 3.1.1 Responsibilities

- Listen on a configured TCP port (default 6379).
- Accept, track, and close client connections.
- Read from/write to sockets using non-blocking I/O.
- Parse incoming RESP frames into a structured command representation.
- Serialize command results back into RESP replies.

#### 3.1.2 Data Structures

- `ClientConnection`
  - Connection identifier.
  - Socket descriptor / handle.
  - Input buffer (byte buffer for partial reads).
  - Output buffer (pending replies; supports pipelining).
  - Current parsing state (RESP frame state machine).
  - Authentication state (authenticated/unauthenticated, username).
  - Selected logical database index.
  - Transaction state (queued commands, WATCH keys).

#### 3.1.3 Protocol Handling

- Use a RESP2 parser for the baseline protocol:
  - Read the first byte to determine type (`+`, `-`, `:`, `$`, `*`).
  - Parse arrays for commands: `*<argc>\r\n$<len>\r\n<cmd>\r\n...`.
  - Support **pipelining** by reading and queuing multiple complete commands before executing them.
- Optional RESP3 support:
  - Negotiated via `HELLO` command.
  - Adds additional reply types (maps, sets, nulls, push messages).

#### 3.1.4 Error Handling

- Malformed RESP → immediate `-ERR protocol error` and optional connection close for severe issues.
- Excessive buffering (e.g., slow client) → use output buffer limits; close clients that exceed configured limits.

### 3.2 Command Layer

#### 3.2.1 Command Registry

- Central **command registry** mapping:
  - Command name (case-insensitive) → command descriptor.
- `CommandDescriptor` fields:
  - Name, arity (exact or minimum/maximum arguments).
  - Key argument positions (for routing and replication).
  - Flags: read-only, write, admin, pubsub, transaction-related.
  - Function pointer / handler reference.
  - Complexity metadata (for SLOWLOG, INFO).

#### 3.2.2 Execution Pipeline

1. **Lookup**: find command descriptor by name.
2. **Validation**:
   - Check argument count.
   - Check access control (auth, ACL, read-only replica).
3. **Key Lookup**:
   - Resolve key(s) in the selected logical DB.
   - Perform type checks.
4. **Execution**:
   - Invoke command handler on main thread with:
     - Reference to DB.
     - Parsed arguments.
     - Execution context (client, time, config, replication flags).
5. **Post-processing**:
   - Update metrics (per-command counts, latency).
   - If write:
     - Log to AOF (if enabled).
     - Replicate to followers.
   - Enqueue reply to client output buffer.

### 3.3 Data Engine

#### 3.3.1 Logical Database Layout

- `Server` contains:
  - Array of `Database` instances: `db[0..N-1]` (N configured in `databases`).
- Each `Database` contains:
  - `dict<key, ValueObject>` keyspace (hash table).
  - Auxiliary structures:
    - Expiration dictionary: `dict<key, expireTimestamp>`.
    - Keyspace stats (key count, per-type counts).

#### 3.3.2 ValueObject Representation

`ValueObject` (per key) holds:

- `type`: enum (string, list, hash, set, zset).
- `encoding`: enum (e.g., raw, compact, integer-encoding).
- `value`: pointer/reference to type-specific structure.
- Optional metadata:
  - Last access time (LRU) or access counters (LFU).

Encodings:

- **Strings**:
  - Small integers → integer encoding.
  - General strings → dynamic byte array (similar to SDS concept).
- **Lists**:
  - Short/small elements → compact representation (e.g., packed array).
  - Large/mixed → linked blocks / chunked list.
- **Hashes**:
  - Small fields → compact encoding (e.g., array of key/value pairs).
  - Larger → dictionary-based hash map.
- **Sets**:
  - Pure integers → compact intset representation.
  - General → hash set.
- **Sorted Sets**:
  - Small → array sorted by score/member.
  - Large → skiplist + hash map for O(log N) access/updates.

Switching between encodings is transparent to the command handlers based on configured thresholds (e.g., max elements / max element length).

#### 3.3.3 Core Data Structures (Conceptual)

- **Hash Table** for keyspace:
  - Open-addressing or chained, with incremental rehashing to avoid latency spikes.
- **Skip List** for sorted sets:
  - Maintains ordering by (score, member).
  - Supports range queries and rank-based operations efficiently.
- **Linked Blocks / Deques** for lists:
  - Push/pop from heads/tails in O(1).
  - Range iteration in O(N).

### 3.4 Expiration Subsystem

#### 3.4.1 Data Structures

- Per database:
  - `expires: dict<key, expireTimestampMillis>` (milliseconds since epoch).
- Expire timestamps share the same key identity as the main keyspace.

#### 3.4.2 Expiration Strategy

Combination of:

- **Lazy expiration**:
  - On key access:
    - Check if key has expiration and `now >= expireTimestamp`.
    - If expired: delete key, return as non-existent.
- **Active expiration** (background task):
  - Periodically (configurable frequency):
    - Randomly sample a subset of keys with expiration.
    - Delete those that are expired.
  - Bound CPU consumption by limiting keys per cycle and time budget.

This ensures:

- Expired keys are eventually removed even if never accessed.
- CPU cost is bounded and tunable (NFR-4.1, FR-3.8).

### 3.5 Eviction Subsystem

#### 3.5.1 Trigger

- Whenever an allocation for new data fails or measured memory usage exceeds `maxmemory`, the eviction subsystem is invoked.

#### 3.5.2 Policy Engine

- Configurable policy controls which keys are candidates for removal:
  - `noeviction`, `allkeys-lru`, `volatile-lru`, `allkeys-lfu`, `volatile-lfu`, `allkeys-random`, `volatile-random`, `volatile-ttl`.

#### 3.5.3 Approximate LRU/LFU Implementation

- To avoid per-key LRU lists (high overhead), myredis uses **sampling-based approximation**:
  - Maintain lightweight access metadata per key:
    - LRU: small timestamp/clock or logical counter.
    - LFU: small counter with decay.
  - On eviction:
    - Randomly sample a configurable number of keys from appropriate pool (all keys or volatile keys).
    - Select best candidate based on policy (least recently used, least frequently used, smallest TTL).
  - Delete selected key(s) and continue until under memory limit or max eviction iterations reached.

Eviction actions are logged and surfaced via metrics.

---

## 4. Persistence Design

### 4.1 Snapshot (RDB-like) Persistence

#### 4.1.1 Overview

Snapshots capture the entire in-memory state at a point in time and write it to a binary file. This supports **point-in-time recovery** and fast startup.

#### 4.1.2 Trigger Mechanisms

- Automatic, based on configured rules (e.g., `(seconds, changes)` combos).
- Manual via commands:
  - `SAVE`: synchronous, blocks main thread (for small datasets).
  - `BGSAVE`: asynchronous, preferred mode for production.

#### 4.1.3 BGSAVE Flow

1. Main thread checks if a background save is already in progress.
2. If not, it starts a background task:
   - Background thread (or process) receives a consistent snapshot of the in-memory data (e.g., via copy-on-write semantics or frozen view).
3. Background task serializes all databases to snapshot file:
   - Writes to temporary file.
   - On success, atomically renames to final snapshot filename.
4. Main thread continues to serve clients; writes occurring during snapshot do not affect the snapshot’s point-in-time view.
5. When complete, background task signals main thread; main thread updates last save time and logs event.

#### 4.1.4 Snapshot Format (Conceptual)

- Header:
  - Magic identifier, version, checksum.
- For each database:
  - DB index.
  - For each key:
    - Type, key bytes, optional expiration.
    - Serialized value (per-type encoding).
- Trailer:
  - Global checksum, footer marker.

### 4.2 Append-Only File (AOF) Persistence

#### 4.2.1 Overview

The AOF mechanism logs mutating commands in logical form so the dataset can be reconstructed by replaying the log. It offers better **durability** granularity than snapshots.

#### 4.2.2 Write Path

1. After a write command successfully executes on the main thread:
   - Serialize the logical command (e.g., RESP array representing the original command).
2. Append serialized command to in-memory AOF buffer.
3. Periodically (per configured `appendfsync` policy):
   - Flush buffer to OS.
   - Optionally call fsync to ensure durability.

Policies:

- `always`: fsync for each command flush.
- `everysec`: background fsync at most once per second.
- `no`: rely on OS flush (best performance, lowest durability).

#### 4.2.3 AOF Rewrite

Over time, the AOF file grows large. Rewriting compacts it:

1. Main thread starts background rewrite task:
   - Background task loads current in-memory snapshot via internal iteration (not from AOF file).
   - It generates a new AOF file representing the **minimal set of commands** needed to reproduce current state (e.g., `SET`, `HSET`, `SADD`, etc.).
2. During rewrite:
   - Main thread continues to append to the active AOF (incremental log).
   - Also buffers the incremental commands in a separate in-memory buffer for the new AOF.
3. When background rewrite finishes:
   - Main thread appends buffered incremental commands to new AOF.
   - Atomically switches new AOF file to become the active one.

This preserves consistency while keeping AOF size manageable.

### 4.3 Recovery Flow

On startup:

1. Read configuration to determine persistence mode.
2. If AOF is enabled and file exists:
   - Prefer AOF replay (more recent data).
3. Else if snapshot exists:
   - Load snapshot file.
4. Validate checksums and format.
5. On errors:
   - Fail fast by default with clear error message.
   - Optionally support recovery modes (e.g., ignore tail, best-effort).

---

## 5. Replication Design

### 5.1 Primary-Replica Architecture

#### 5.1.1 Roles

- **Primary**:
  - Accepts writes.
  - Sends replication stream to replicas.
- **Replica**:
  - Connects to primary.
  - Receives and applies replication stream.
  - Usually read-only (configurable).

### 5.2 Replication State Machine

For each replica:

1. **Connect & Handshake**:
   - Establish TCP connection.
   - Authenticate if necessary.
   - Send replication negotiation command (e.g., PSYNC).
2. **Synchronization Mode Decision**:
   - If primary has no history for replica (first connection or backlog gap):
     - Perform **full resync**.
   - Else:
     - Perform **partial resync** from a given offset.
3. **Full Resync**:
   - Primary sends current dataset snapshot (same format as snapshot persistence, possibly streamed).
   - During snapshot transmission, primary buffers new write commands.
   - After snapshot load, primary sends buffered commands, then continues live streaming.
4. **Partial Resync**:
   - Primary maintains a **replication backlog** circular buffer with recent write commands.
   - Replica provides last known offset.
   - If present in backlog, primary sends from that offset forward, then live stream.

### 5.3 Replication Data Structures

- Global, on primary:
  - `replicationBacklog`: circular buffer of serialized write commands.
  - `globalReplicationOffset`: 64-bit counter, incremented per byte sent.
  - `replicas[]`: list of connected replicas, each with:
    - Connection info.
    - Current offset.
    - State (handshaking, syncing, online).

### 5.4 Consistency Guarantees

- Asynchronous by default:
  - Writes are considered successful once applied locally and queued for replication.
- Optional synchronous behavior using a WAIT-like command:
  - Client can request that a write be acknowledged only after N replicas have confirmed receipt up to a given offset.

### 5.5 Failover

- **Manual failover**:
  - Operator issues commands on a replica to **promote** it:
    - Stop replication.
    - Enable writes.
    - Reconfigure other nodes to follow new primary.
- **Automatic failover**:
  - Left for external coordinator (e.g., sentinel-like system) that:
    - Monitors node health.
    - Decides promotions and reconfiguration.

---

## 6. Transaction & WATCH Design

### 6.1 MULTI/EXEC

- Client issuing `MULTI`:
  - Client connection enters **transaction mode**.
  - Subsequent commands are **queued** (not executed immediately).
  - `EXEC` causes:
    - Validation of queued commands.
    - Atomic execution of the sequence on the main thread.
    - Replies collected into an array and returned.
- `DISCARD`:
  - Clears queue and exits transaction mode.

### 6.2 WATCH (Optimistic Concurrency)

- For each client:
  - Maintain set of **watched keys** and a logical **version** or modification counter of those keys.
- On `WATCH k1 k2 ...`:
  - Register interest in the current versions of those keys.
- Any write to a watched key:
  - Marks **transactions of watching clients** as dirty.
- On `EXEC`:
  - If transaction is dirty (any watched key changed):
    - Return null / special failure reply (no commands executed).
  - Else:
    - Execute queued commands atomically.

---

## 7. Observability Design

### 7.1 Logging

- Central logging subsystem:
  - Receives log events from all components.
  - Applies runtime log level filter.
  - Writes to configured sinks (stdout/file/syslog).
- Log event structure:
  - Timestamp, level, component, message, context (e.g., client id, command name).

### 7.2 Metrics

- In-memory metrics registry:
  - Counters: commands processed, per-command counts, connections.
  - Gauges: used memory, key counts, replicas connected.
  - Histograms: per-command latency buckets.
- Exposed via:
  - `INFO` command structured output.
  - Optional metrics endpoint (e.g., HTTP/Prometheus) in future.

### 7.3 Introspection Commands

- `INFO`:
  - Collects point-in-time snapshot of metrics and configuration.
- `MONITOR`:
  - Streams every command processed in real-time (for debugging).
- `SLOWLOG`:
  - Circular buffer of slow commands (threshold configurable).
- `CLIENT LIST`, `CLIENT KILL`:
  - Introspection and control of client connections.

---

## 8. Configuration & Deployment Design

### 8.1 Configuration Model

- Hierarchical configuration:
  - Loaded from file at startup.
  - Overridable via environment variables and CLI flags.
  - Subset can be updated at runtime via `CONFIG SET`.
- Major sections:
  - `server` (network, process options).
  - `memory` (limits, policies).
  - `persistence` (snapshot/AOF settings).
  - `replication`.
  - `security`.
  - `logging`.

### 8.2 Startup Flow

1. Parse config sources (file, env, CLI).
2. Initialize logging, metrics, and global state.
3. Initialize data structures for databases.
4. Load persistence (AOF or snapshot) if enabled.
5. Initialize network listener (bind, listen).
6. Enter event loop and start accepting clients.

### 8.3 Shutdown Flow

1. Stop accepting new connections.
2. Optionally block writes (drain in-flight commands).
3. If configured to save on shutdown:
   - Trigger final snapshot or AOF flush.
4. Close client connections gracefully.
5. Flush remaining logs/metrics.

---

## 9. Performance & Scalability Considerations

### 9.1 Hot Path Optimizations

- Minimize allocations in GET/SET and other common commands.
- Use reusable buffers for RESP serialization.
- Avoid large blocking operations on main thread (offload I/O-heavy tasks).

### 9.2 Incremental Operations

- Hash table rehashing:
  - Performed incrementally across operations to avoid latency spikes.
- Expiration and eviction:
  - Performed in small batches with configurable CPU budget.

### 9.3 Horizontal Scaling (Future)

- The initial design focuses on a **single-node** instance that can be used as:
  - Standalone cache.
  - Primary or replica in a manually or externally managed topology.
- Future cluster mode can be built on:
  - Consistent hashing or hash slots.
  - Redirection commands (MOVED-style).
  - Sharding-aware clients.

---

## 10. Security & Access Control Design

### 10.1 Authentication

- Password/ACL-based:
  - Credentials configured in config file.
  - Optional username/password model for fine-grained ACL.
- Connections:
  - Start unauthenticated; restricted to AUTH/HELLO/PING until authenticated (if security is enabled).

### 10.2 Command-Level Restrictions

- Command registry holds security flags:
  - Admin-only, dangerous (e.g., FLUSHALL, CONFIG).
- Configuration allows:
  - Disabling commands.
  - Renaming commands to obfuscated names.

---

## 11. Extensibility Strategy

### 11.1 New Commands

- Design the command handler interface to be:
  - Stateless with respect to global design (driven by `ExecutionContext`).
  - Pluggable via registry.

### 11.2 New Data Types

- Abstract data type API:
  - Each type defines operations used by commands (e.g., length, iterator, serialization).
  - Persistence and replication rely on these standardized hooks.

### 11.3 Modules (Future)

- Reserve an internal boundary (`Module API`) that:
  - Exposes safe subset of server capabilities.
  - Allows loading/unloading of modules adding commands and data types.

---

## 12. Advanced Features Design (Future/Optional)

This section covers features that are **not in the initial v1 scope** but are important for a complete Redis-like system. These designs ensure the architecture can accommodate these features without major rewrites.

### 12.1 Cluster Mode Design

#### 12.1.1 Overview
**Cluster mode** is a critical feature for horizontal scaling, enabling myredis to distribute data across multiple nodes. It provides automatic sharding, high availability, and transparent client access. While not in v1 scope, the architecture must be designed to support it.

**Key Benefits:**
- **Horizontal scaling**: Distribute data across multiple nodes.
- **High availability**: Automatic failover when nodes fail.
- **Transparent access**: Clients can connect to any node.
- **Zero-downtime resharding**: Add/remove nodes without stopping service.

#### 12.1.2 Architecture Components

**Hash Slot Distribution:**
- Keyspace partitioned into **16,384 hash slots** (0-16383).
- Key-to-slot mapping: `CRC16(key) % 16384`.
- Hash tags: `{tag}key` ensures multiple keys map to same slot (e.g., `{user:1000}:name` and `{user:1000}:email` map to same slot).
- Each master node owns a subset of slots (can be reassigned dynamically).
- Slots can be reassigned without downtime.

**Cluster Topology:**
- Each node maintains:
  - **Cluster state**: mapping of slot → node assignments (which node owns which slots).
  - **Node list**: all known nodes with:
    - Node ID (160-bit random identifier).
    - Role (master/replica).
    - Slot assignments.
    - IP address and ports (client port, cluster bus port).
    - Flags (myself, master, replica, fail, handshake, etc.).
  - **Cluster bus**: separate TCP port (client port + 10000) for node-to-node communication.
- Gossip protocol: nodes exchange cluster state via PING/PONG messages.
- Cluster state converges eventually (eventual consistency).

**Node Communication:**
- **Cluster bus protocol** (binary, different from RESP):
  - **PING/PONG**: Heartbeat and cluster state exchange.
  - **MEET**: Node discovery (add new node to cluster).
  - **FAIL**: Failure notification (node marked as failed).
  - **PUBLISH**: Cluster-wide pub/sub message propagation.
  - **UPDATE**: Slot reassignment notification.
  - **FAILOVER_AUTH_REQUEST**: Replica requesting promotion.
  - **FAILOVER_AUTH_ACK**: Master acknowledging failover vote.

**Cluster Configuration:**
- Cluster configuration stored in `nodes.conf` file (persisted).
- Contains: node list, slot assignments, node states.
- Loaded on startup, updated on topology changes.

#### 12.1.3 Client Interaction

**Connection Model:**
- Clients can connect to **any node** in cluster.
- Nodes act as **smart proxies**: redirect clients to correct node.
- Clients maintain **slot-to-node mapping** (cached, updated on redirection).

**Redirection Mechanisms:**

**MOVED Redirection:**
- When client sends command for key not in node's slots:
  - Node returns: `-MOVED <slot> <node-ip>:<port>`.
  - Client updates slot mapping: `slotCache[slot] = node`.
  - Client retries command on correct node.
- MOVED indicates **permanent** redirection (slot ownership changed).

**ASK Redirection:**
- During slot migration:
  - Source node returns: `-ASK <slot> <target-node-ip>:<port>`.
  - Client sends `ASKING` command to target node.
  - Then sends original command.
- ASK indicates **temporary** redirection (migration in progress).

**Multi-Key Operations:**
- Commands operating on multiple keys:
  - **Same slot**: Execute normally (use hash tags: `{tag}key1`, `{tag}key2`).
  - **Different slots**: Return `-CROSSSLOT Keys in request don't hash to the same slot`.
- Commands that support multi-key operations:
  - `MGET`, `MSET`, `DEL` (multiple keys) - require same slot.
  - `SUNION`, `SINTER` (multiple sets) - require same slot.
  - Transactions (`MULTI/EXEC`) - all keys must be in same slot.

**Client Slot Mapping:**
- Clients maintain `slotCache: array[16384] of node`.
- Initialized via `CLUSTER SLOTS` command (returns slot ranges → node mappings).
- Updated on MOVED/ASK redirections.
- Refreshed periodically or on cluster topology changes.

#### 12.1.4 Slot Migration & Resharding

**Resharding Process:**

1. **Initiate Migration:**
   - Admin issues: `CLUSTER SETSLOT <slot> MIGRATING <target-node-id>` on source.
   - Admin issues: `CLUSTER SETSLOT <slot> IMPORTING <source-node-id>` on target.

2. **Key Migration:**
   - Source node iterates keys in migrating slot.
   - For each key:
     - Serialize key-value pair.
     - Send `MIGRATE` command to target node.
     - Target node receives and stores key.
     - Source node deletes key locally.
   - Migration can be done incrementally (keys migrated on access).

3. **Handling Requests During Migration:**
   - **Reads**: Source node serves if key exists locally.
   - **Writes**: Source node returns ASK redirect to target.
   - **New keys**: Target node accepts (slot in IMPORTING state).

4. **Complete Migration:**
   - After all keys migrated:
     - Admin issues: `CLUSTER SETSLOT <slot> NODE <target-node-id>` on all nodes.
     - Cluster state updated: slot ownership transferred.
     - All nodes acknowledge: slot now owned by target.

**Consistency During Migration:**
- **Reads**: Both nodes can serve (source has old data, target has migrated data).
- **Writes**: Always redirected to target (ensures consistency).
- **No data loss**: Keys migrated atomically.

**Automated Resharding:**
- `CLUSTER REBALANCE` command (future):
  - Analyzes slot distribution.
  - Calculates optimal slot assignments.
  - Performs migrations automatically.

#### 12.1.5 Failure Detection & Failover

**Failure Detection:**

1. **PING/PONG Heartbeat:**
   - Each node pings random nodes periodically (default: every 1 second).
   - PING includes: node's view of cluster state.
   - PONG includes: node's view of cluster state.
   - If no PONG received within timeout (default: 5 seconds): mark as `PFAIL` (possible failure).

2. **Failure Propagation:**
   - Node marks unreachable node as `PFAIL`.
   - Node includes `PFAIL` status in PING messages to other nodes.
   - If majority of masters agree: mark as `FAIL` (confirmed failure).

3. **Failure Conditions:**
   - Node marked `FAIL` if:
     - Majority of masters agree it's unreachable.
     - Or: node itself reports another node as `FAIL`.

**Automatic Failover:**

1. **Replica Detection:**
   - Replica detects master failure (master marked as `FAIL`).
   - Replica waits for `FAILOVER_AUTH_DELAY` (default: 0, can be configured).

2. **Election Process:**
   - Replica broadcasts `FAILOVER_AUTH_REQUEST` to all masters.
   - Masters vote (one vote per master, one vote per epoch).
   - If replica receives majority votes: elected as new master.

3. **Promotion:**
   - Replica promotes itself to master.
   - Takes over master's slots.
   - Updates cluster state: broadcasts `UPDATE` message.
   - Other nodes update their cluster state.

4. **Replication Setup:**
   - Other replicas of old master reconnect to new master.
   - Cluster continues operating with new master.

**Manual Failover:**
- `CLUSTER FAILOVER [FORCE|TAKEOVER]`:
  - `FORCE`: Force failover even if master appears healthy.
  - `TAKEOVER`: Immediate failover without election (dangerous).

#### 12.1.6 Cluster Commands

**Management Commands:**

- `CLUSTER INFO`: Cluster status and statistics.
- `CLUSTER NODES`: Human-readable node list.
- `CLUSTER MEET <ip> <port>`: Add node to cluster.
- `CLUSTER FORGET <node-id>`: Remove node from cluster.
- `CLUSTER REPLICATE <node-id>`: Configure node as replica of master.
- `CLUSTER FAILOVER [FORCE|TAKEOVER]`: Manual failover.
- `CLUSTER ADDSLOTS <slot> [slot ...]`: Assign slots to node.
- `CLUSTER DELSLOTS <slot> [slot ...]`: Remove slot assignments.
- `CLUSTER SETSLOT <slot> <state> [node-id]`: Set slot state (MIGRATING, IMPORTING, NODE, STABLE).
- `CLUSTER GETKEYSINSLOT <slot> <count>`: Get keys in slot (for migration).
- `CLUSTER KEYSLOT <key>`: Calculate slot for key.
- `CLUSTER COUNTKEYSINSLOT <slot>`: Count keys in slot.
- `CLUSTER SLOTS`: Return slot-to-node mapping (for clients).

**Client Commands:**

- `ASKING`: Signal that next command is for migrating slot.
- `READONLY`: Enable read-only mode on replica (read local data).

#### 12.1.7 Cluster Architecture Integration

**Integration Points:**

1. **Command Layer:**
   - Commands check if cluster mode enabled.
   - Commands calculate key slots.
   - Commands verify slot ownership or redirect.

2. **Network Layer:**
   - Cluster bus listener (separate port).
   - Cluster protocol parser (binary format).
   - Gossip message handler.

3. **Data Engine:**
   - Slot-based key filtering (for migration).
   - Slot ownership checks.

4. **Replication:**
   - Cluster-aware replication (replicas follow masters).
   - Replication stream includes slot information.

**Configuration:**
- `cluster-enabled yes`: Enable cluster mode.
- `cluster-config-file nodes.conf`: Cluster config file path.
- `cluster-node-timeout <ms>`: Node timeout for failure detection.
- `cluster-require-full-coverage yes`: Require all slots covered (default: yes).
- `cluster-announce-ip <ip>`: IP address to announce to other nodes.
- `cluster-announce-port <port>`: Port to announce.
- `cluster-announce-bus-port <port>`: Cluster bus port to announce.

#### 12.1.8 Cluster Limitations & Considerations

**Limitations:**
- Multi-key operations require same slot (use hash tags).
- Transactions limited to single slot.
- Lua scripts must access keys in same slot.
- Pub/Sub works cluster-wide but messages broadcast to all nodes.

**Considerations:**
- **Minimum nodes**: 3 masters minimum (for quorum).
- **Recommended**: 3 masters + 3 replicas (6 nodes) for HA.
- **Network**: Low latency between nodes critical.
- **Split-brain**: Requires majority of masters to be available.

**Use Cases:**
- Large datasets exceeding single node memory.
- High throughput requiring horizontal scaling.
- High availability requirements (automatic failover).
- Multi-region deployments (with considerations for latency).

### 12.2 Pub/Sub Design

#### 12.2.1 Overview
Pub/Sub enables **decoupled messaging** where publishers send messages to channels without knowing subscribers, and subscribers listen to channels without knowing publishers.

#### 12.2.2 Data Structures

**Channel Subscriptions:**
- Per connection: `subscribedChannels: set<channelName>`.
- Global: `channelSubscribers: dict<channelName, set<clientConnection>>`.

**Pattern Subscriptions:**
- Per connection: `subscribedPatterns: set<pattern>` (glob-style: `news.*`).
- Global: `patternSubscribers: dict<pattern, set<clientConnection>>`.

#### 12.2.3 Command Flow

**SUBSCRIBE channel [channel ...]:**
1. Add channels to connection's subscribed set.
2. Add connection to each channel's subscriber set.
3. Connection enters **pub/sub mode**:
   - Only accepts: SUBSCRIBE, UNSUBSCRIBE, PSUBSCRIBE, PUNSUBSCRIBE, PING, QUIT, RESET.
   - Replies change to push messages (RESP3 push type or RESP2 array format).

**PUBLISH channel message:**
1. Look up channel subscribers.
2. Send message to all subscribers:
   - Format: `["message", channel, message]` (RESP2) or push type (RESP3).
3. Look up pattern subscribers, match channel against patterns.
4. Return integer count of subscribers that received message.

**UNSUBSCRIBE:**
- Remove from channel/pattern subscriber sets.
- Exit pub/sub mode if no subscriptions remain.

#### 12.2.4 Message Delivery Semantics

- **At-most-once delivery**: Messages not persisted.
- If subscriber disconnects: messages lost.
- No acknowledgment mechanism (use Streams for guaranteed delivery).

#### 12.2.5 Cluster Considerations

- PUBLISH broadcasts to all nodes in cluster.
- Subscribers can connect to any node.
- Each node maintains local subscriber lists.

### 12.3 Streams Design

#### 12.3.1 Overview
Streams provide a **log-like data structure** with message ordering, consumer groups, and delivery guarantees. Inspired by Kafka.

#### 12.3.2 Data Structure

**Stream Entry:**
- ID: `milliseconds-sequence` (e.g., `1609459200000-0`).
- Fields: map of string field-value pairs.
- Stored in sorted set (by ID) + hash for field storage.

**Stream Metadata:**
- `stream:key` → sorted set of entry IDs.
- `stream:key:fields:<id>` → hash of field-value pairs.
- Length, last ID, max length.

#### 12.3.3 Core Commands

**XADD key ID field value [field value ...]:**
- Append entry to stream.
- Auto-generate ID if `*` provided.
- Optional MAXLEN/MINID for automatic trimming.
- Returns: entry ID.

**XREAD [COUNT count] [BLOCK milliseconds] STREAMS key [key ...] id [id ...]:**
- Read entries with ID > specified ID.
- Blocking: wait for new entries if none available.
- Returns: array of stream entries.

**XRANGE key start end [COUNT count]:**
- Range query by ID.
- `-` and `+` for start/end of stream.

**XDEL key id [id ...]:**
- Delete entries (mark as deleted, lazy removal).

#### 12.3.4 Consumer Groups

**Group Structure:**
- `stream:key:groups:<group>` → hash of group metadata.
- `stream:key:group:<group>:pending` → sorted set of pending entries.
- `stream:key:group:<group>:consumers:<consumer>` → last delivered ID.

**XGROUP CREATE key group id [MKSTREAM]:**
- Create consumer group.
- `id`: starting position (`0` for beginning, `$` for new entries).

**XREADGROUP GROUP group consumer [COUNT count] [BLOCK ms] STREAMS key [key ...] id [id ...]:**
- Read from group perspective.
- `>`: read new messages not delivered to group.
- `0`: read pending messages for this consumer.
- Marks messages as pending.

**XACK key group id [id ...]:**
- Acknowledge message processing.
- Removes from pending list.

**XPENDING key group [start end count] [consumer]:**
- Query pending messages.

**XCLAIM key group consumer min-idle-time id [id ...]:**
- Reassign pending messages from idle consumers.

#### 12.3.5 Persistence & Replication

- Streams persisted in snapshots/AOF like other data types.
- Replication: XADD commands replicated to replicas.
- Consumer group state replicated separately.

### 12.4 Lua Scripting Design

#### 12.4.1 Overview
Lua scripting enables **server-side execution** of custom logic with atomicity guarantees. Scripts execute atomically and block other operations.

#### 12.4.2 Script Execution Model

**EVAL script numkeys key [key ...] arg [arg ...]:**
1. Parse Lua script.
2. Set up sandbox environment:
   - `redis` object for command calls.
   - `KEYS` array (from numkeys).
   - `ARGV` array (remaining arguments).
   - Limited Lua libraries (no file I/O, network).
3. Execute script atomically (blocks main thread).
4. Return script result (converted to RESP).

**EVALSHA sha1 numkeys key [key ...] arg [arg ...]:**
- Execute cached script by SHA1 hash.
- Reduces bandwidth.

**SCRIPT LOAD script:**
- Load script, return SHA1.

**SCRIPT FLUSH:**
- Clear script cache.

#### 12.4.3 Sandbox Design

**Allowed Operations:**
- `redis.call(command, ...)`: Execute Redis command, error stops script.
- `redis.pcall(command, ...)`: Execute Redis command, return error as value.
- Limited Lua stdlib: `math`, `string`, `table`, `cjson`, `cmsgpack`, `bit`.

**Restrictions:**
- No file system access.
- No network access.
- No `os.execute`, `io`, `package.loadlib`.
- Execution time limit (configurable, default: 5 seconds).
- Memory limit (configurable).

**Security Considerations:**
- Scripts can only access keys passed via KEYS (enforced by key access checks).
- Scripts cannot break out of sandbox (validate bytecode, restrict dangerous functions).

#### 12.4.4 Replication & Persistence

- Scripts replicated as:
  - Full script (EVAL) to replicas.
  - Or individual commands generated by script (if deterministic).
- Scripts not persisted (re-executed on recovery).

### 12.5 Bitmap Operations Design

#### 12.5.1 Overview
Bitmaps are **bit-level operations on string values**. Not a separate data type, but operations on strings treated as bit arrays.

#### 12.5.2 Implementation

**String as Bit Array:**
- String bytes interpreted as bits:
  - Byte 0: bits 0-7.
  - Byte 1: bits 8-15.
  - etc.
- Strings auto-expand when setting bits beyond current length.

**Core Commands:**

**SETBIT key offset value:**
- Set bit at offset (0 or 1).
- Auto-expand string if needed.
- Returns: previous bit value.
- Time complexity: O(1).

**GETBIT key offset:**
- Get bit at offset.
- Returns 0 if offset beyond string length or key doesn't exist.
- Time complexity: O(1).

**BITCOUNT key [start end [BYTE|BIT]]:**
- Count set bits (population count).
- Optional range (byte or bit units).
- Time complexity: O(N).

**BITOP operation destkey key [key ...]:**
- Bitwise operations: AND, OR, XOR, NOT.
- Time complexity: O(N).

**BITPOS key bit [start [end [BYTE|BIT]]]:**
- Find first bit set/clear.
- Time complexity: O(N).

#### 12.5.3 Use Cases

- User activity tracking (daily active users).
- Feature flags (compact boolean storage).
- Bloom filters (probabilistic membership).

### 12.6 Geospatial Operations Design

#### 12.6.1 Overview
Geospatial operations enable **location-based queries** using sorted sets with geohash-encoded coordinates as scores.

#### 12.6.2 Geohash Encoding

**Geohash Algorithm:**
- Encode (latitude, longitude) → 52-bit integer score.
- Allows sorting by geographic proximity.
- Stored in sorted set: member = location name, score = geohash.

**Implementation:**
- Use standard geohash algorithm (interleave lat/lon bits).
- 52-bit precision sufficient for ~1cm accuracy.

#### 12.6.3 Core Commands

**GEOADD key [NX|XX] [CH] longitude latitude member [longitude latitude member ...]:**
- Add locations to geospatial index.
- Converts coordinates to geohash score.
- Stores in sorted set.
- Returns: integer count of added members.

**GEODIST key member1 member2 [unit]:**
- Calculate distance between two members.
- Units: m, km, mi, ft.
- Time complexity: O(1).

**GEORADIUS key longitude latitude radius unit [WITHDIST] [WITHCOORD] [WITHHASH] [COUNT count] [ASC|DESC]:**
- Find members within radius.
- Returns: array of members (with optional distance, coordinates, hash).
- Time complexity: O(N+log M) where N is results, M is index size.

**GEOSEARCH key [FROMMEMBER member] [FROMLONLAT longitude latitude] [BYRADIUS radius unit] [BYBOX width height unit] [ASC|DESC] [COUNT count] [WITHCOORD] [WITHDIST] [WITHHASH]:**
- Modern replacement for GEORADIUS.
- Supports box queries in addition to radius.

**GEOHASH key member [member ...]:**
- Get geohash string representation.
- Returns: array of geohash strings.

#### 12.6.4 Implementation Notes

- Built on sorted sets (no new data type needed).
- Geohash encoding/decoding in command layer.
- Range queries use sorted set range operations.

### 12.7 HyperLogLog Design

#### 12.7.1 Overview
HyperLogLog provides **probabilistic cardinality estimation** with constant memory (~12KB per structure) and high accuracy.

#### 12.7.2 Data Structure

**HLL Representation:**
- Array of registers (typically 16384 registers, 6 bits each ≈ 12KB).
- Each register stores maximum leading zero count for hash values in bucket.

**Algorithm:**
- Hash input value.
- Use first bits to select register (bucket).
- Count leading zeros in remaining bits.
- Store maximum leading zeros per register.
- Cardinality estimate: `constant * registers^2 / sum(2^(-register_value))`.

#### 12.7.3 Core Commands

**PFADD key element [element ...]:**
- Add elements to HLL.
- Returns: 1 if cardinality changed, 0 otherwise.
- Time complexity: O(1) per element.

**PFCOUNT key [key ...]:**
- Estimate cardinality.
- For multiple keys: returns union cardinality.
- Time complexity: O(1) with small constant.

**PFMERGE destkey sourcekey [sourcekey ...]:**
- Merge HLLs (union).
- Time complexity: O(N) where N is number of registers.

#### 12.7.4 Use Cases

- Unique visitor counting (approximate).
- Distinct value estimation in large datasets.
- Set cardinality without storing full set.

### 12.8 Feature Implementation Priority

**Phase 1 (Core v1):**
- Basic data types (strings, lists, hashes, sets, sorted sets).
- Persistence (RDB, AOF).
- Replication (primary-replica).
- Transactions (MULTI/EXEC/WATCH).

**Phase 2 (Enhanced Features):**
- Pub/Sub.
- Bitmap operations.
- HyperLogLog.

**Phase 3 (Advanced Features):**
- Streams.
- Lua scripting.
- Geospatial operations.

**Phase 4 (Scalability):**
- Cluster mode.
- Advanced replication features (sentinel, automatic failover).

---

## 13. Mapping to REQ.md

This HLD directly implements and clarifies the following major areas from `REQ.md`:

- **System Overview & Architecture** (REQ §2) → Sections 2–3.
- **Data Model & Data Types** (REQ §6) → Section 3.3.
- **Persistence** (REQ §7) → Section 4.
- **Replication** (REQ §8) → Section 5.
- **Transactions** (REQ §3.9) → Section 6.
- **Observability** (REQ §11) → Section 7.
- **Operational & Deployment** (REQ §§12, 18) → Section 8.
- **Performance & Scalability** (REQ §§4.1, 13) → Section 9.
- **Security** (REQ §10) → Section 10.
- **Extensibility** (REQ §15) → Section 11.
- **Advanced Features** (Future) → Section 12.

### Missing Features Summary

The following Redis features are **not included in REQ.md v1.0** but are designed in Section 12 for future implementation:

1. ✅ **Cluster Mode** (Section 12.1) - Hash slots, sharding, node communication
2. ✅ **Pub/Sub** (Section 12.2) - Publish/Subscribe messaging
3. ✅ **Streams** (Section 12.3) - Log-like structure with consumer groups
4. ✅ **Lua Scripting** (Section 12.4) - Server-side script execution
5. ✅ **Bitmap Operations** (Section 12.5) - Bit-level string operations
6. ✅ **Geospatial** (Section 12.6) - Location-based queries
7. ✅ **HyperLogLog** (Section 12.7) - Probabilistic cardinality

Implementation teams can now produce a **low-level design (LLD)** and code structure based on this HLD while remaining consistent with the requirements.

