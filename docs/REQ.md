# myredis Requirements Specification

**Version:** 1.0  
**Date:** 2026-02-10  
**Status:** Draft

---

## Table of Contents

1. [Executive Summary](#1-executive-summary)
2. [System Overview](#2-system-overview)
3. [Functional Requirements](#3-functional-requirements)
4. [Non-Functional Requirements](#4-non-functional-requirements)
5. [Protocol Requirements](#5-protocol-requirements)
6. [Data Model Requirements](#6-data-model-requirements)
7. [Persistence Requirements](#7-persistence-requirements)
8. [Replication Requirements](#8-replication-requirements)
9. [Memory Management Requirements](#9-memory-management-requirements)
10. [Security Requirements](#10-security-requirements)
11. [Observability Requirements](#11-observability-requirements)
12. [Operational Requirements](#12-operational-requirements)
13. [Performance Requirements](#13-performance-requirements)
14. [Reliability Requirements](#14-reliability-requirements)
15. [Extensibility Requirements](#15-extensibility-requirements)
16. [Compatibility Requirements](#16-compatibility-requirements)
17. [Testing Requirements](#17-testing-requirements)
18. [Deployment Requirements](#18-deployment-requirements)

---

## 1. Executive Summary

### 1.1 Purpose

This document specifies the requirements for **myredis**, a high-performance, in-memory key-value data store server. The system shall provide fast data access, rich data structures, optional persistence, and replication capabilities suitable for caching, session storage, real-time applications, and distributed systems.

### 1.2 Scope

myredis shall be a standalone server application that:
- Accepts client connections over TCP
- Stores data primarily in memory for fast access
- Supports multiple data types (strings, lists, hashes, sets, sorted sets)
- Provides optional persistence mechanisms
- Supports replication for high availability
- Offers configurable eviction policies
- Exposes operational metrics and logging

### 1.3 Design Principles

1. **Performance First**: Sub-millisecond latency for common operations
2. **Simplicity**: Clear, predictable behavior and minimal configuration
3. **Correctness**: Well-defined semantics and failure modes
4. **Observability**: Comprehensive metrics, logging, and introspection
5. **Extensibility**: Architecture supports future enhancements without major rewrites

---

## 2. System Overview

### 2.1 System Architecture

myredis shall operate as a **single-server process** that:

- Listens on a configurable TCP port (default: 6379)
- Maintains an in-memory data store organized into logical databases
- Processes client commands sequentially or with controlled concurrency
- Supports background operations (snapshots, replication, expiration)
- Provides administrative and introspection commands

### 2.2 Core Components

The system shall consist of the following logical components:

1. **Network Layer**: TCP server, connection management, protocol parsing
2. **Command Processor**: Command routing, validation, execution
3. **Data Engine**: In-memory storage, data structures, type system
4. **Expiration Engine**: TTL tracking, lazy and active expiration
5. **Persistence Engine**: Snapshot and append-only log mechanisms
6. **Replication Engine**: Primary-replica synchronization and failover
7. **Memory Manager**: Eviction policies, memory tracking
8. **Observability Layer**: Metrics, logging, introspection commands

### 2.3 Execution Model

The system shall support one of the following execution models:

- **Option A**: Single-threaded event loop (simpler, proven model)
- **Option B**: Multi-threaded with thread-safe data structures (higher throughput potential)

The chosen model must ensure:
- Commands execute atomically (no interleaving of operations on the same key)
- Predictable ordering of operations
- No race conditions in core data structures

---

## 3. Functional Requirements

### 3.1 Connection Management

#### FR-3.1.1: Client Connections
- The system MUST accept multiple concurrent client connections
- Each connection MUST be independent and isolated
- Connections MUST persist until explicitly closed by client or server

#### FR-3.1.2: Connection Lifecycle
- The system MUST support graceful connection closure
- The system MUST detect and clean up dead/stale connections
- The system MUST support configurable connection timeout

#### FR-3.1.3: Connection Limits
- The system MUST support configurable maximum number of concurrent connections
- When limit is reached, the system MUST reject new connections with appropriate error

### 3.2 Keyspace Operations

#### FR-3.2.1: Key Naming
- Keys MUST be binary-safe strings
- Keys MUST support a configurable maximum length (default: 512 MB)
- Keys MUST be case-sensitive

#### FR-3.2.2: Key Operations
The system MUST support the following key operations:

- **DEL key [key ...]**: Delete one or more keys
  - Returns: Integer count of keys deleted
  - Time complexity: O(N) where N is number of keys

- **EXISTS key [key ...]**: Check existence of one or more keys
  - Returns: Integer count of existing keys
  - Time complexity: O(N) where N is number of keys

- **KEYS pattern**: Find keys matching pattern
  - Pattern supports wildcards: `*` (any chars), `?` (single char), `[abc]` (character class)
  - Returns: Array of matching keys
  - Time complexity: O(N) where N is total keys
  - **WARNING**: Should be avoided in production; SCAN preferred for large datasets

- **SCAN cursor [MATCH pattern] [COUNT count]**: Iterate keyspace
  - Returns: Cursor and array of keys
  - Time complexity: O(1) per call, O(N) for full iteration
  - Cursor-based iteration MUST be stateless (cursor encodes position)

- **RANDOMKEY**: Return a random key
  - Returns: Bulk string (key) or null if database empty
  - Time complexity: O(1)

- **RENAME key newkey**: Rename a key
  - Returns: Simple string "OK" or error if newkey exists
  - Time complexity: O(1)

- **RENAMENX key newkey**: Rename key only if newkey doesn't exist
  - Returns: Integer 1 if renamed, 0 if newkey exists
  - Time complexity: O(1)

- **TYPE key**: Return the data type of a key
  - Returns: Simple string: "string", "list", "hash", "set", "zset", "none"
  - Time complexity: O(1)

#### FR-3.2.3: Logical Databases
- The system MUST support multiple logical databases (default: 16, configurable)
- Databases MUST be identified by numeric index (0 to N-1)
- The system MUST support **SELECT index** command to switch databases
- Each database MUST be isolated (keys in different databases don't conflict)
- The system MUST support **FLUSHDB** (clear current database) and **FLUSHALL** (clear all databases)

### 3.3 String Operations

#### FR-3.3.1: Basic String Operations
The system MUST support:

- **SET key value [EX seconds|PX milliseconds] [NX|XX]**: Set key to value
  - EX: Set expiration in seconds
  - PX: Set expiration in milliseconds
  - NX: Only set if key doesn't exist
  - XX: Only set if key exists
  - Returns: "OK" or null (if NX/XX condition not met)
  - Time complexity: O(1)

- **GET key**: Get value of key
  - Returns: Bulk string (value) or null if key doesn't exist
  - Time complexity: O(1)

- **GETSET key value**: Atomically set key to value and return old value
  - Returns: Bulk string (old value) or null if key didn't exist
  - Time complexity: O(1)

- **MGET key [key ...]**: Get multiple keys atomically
  - Returns: Array of values (null for non-existent keys)
  - Time complexity: O(N) where N is number of keys

- **MSET key value [key value ...]**: Set multiple keys atomically
  - Returns: "OK"
  - Time complexity: O(N) where N is number of keys

- **MSETNX key value [key value ...]**: Set multiple keys only if none exist
  - Returns: Integer 1 if all set, 0 if any existed
  - Time complexity: O(N) where N is number of keys

- **STRLEN key**: Get length of string value
  - Returns: Integer length or 0 if key doesn't exist
  - Time complexity: O(1)

- **APPEND key value**: Append value to string
  - Returns: Integer length of string after append
  - Time complexity: O(1) amortized

#### FR-3.3.2: Numeric Operations
The system MUST support:

- **INCR key**: Increment integer value by 1
  - Returns: Integer new value
  - Error if value is not an integer or out of range
  - Time complexity: O(1)

- **INCRBY key increment**: Increment integer value by increment
  - Returns: Integer new value
  - Time complexity: O(1)

- **DECR key**: Decrement integer value by 1
  - Returns: Integer new value
  - Time complexity: O(1)

- **DECRBY key decrement**: Decrement integer value by decrement
  - Returns: Integer new value
  - Time complexity: O(1)

- **INCRBYFLOAT key increment**: Increment float value by increment
  - Returns: Bulk string (new value as decimal)
  - Time complexity: O(1)

### 3.4 List Operations

#### FR-3.4.1: List Data Structure
- Lists MUST be ordered collections of strings
- Lists MUST support operations at both ends (head and tail)
- Lists MUST support indexing by position

#### FR-3.4.2: List Commands
The system MUST support:

- **LPUSH key element [element ...]**: Prepend elements to list
  - Returns: Integer length of list after push
  - Time complexity: O(N) where N is number of elements

- **RPUSH key element [element ...]**: Append elements to list
  - Returns: Integer length of list after push
  - Time complexity: O(N) where N is number of elements

- **LPOP key**: Remove and return first element
  - Returns: Bulk string (element) or null if list empty
  - Time complexity: O(1)

- **RPOP key**: Remove and return last element
  - Returns: Bulk string (element) or null if list empty
  - Time complexity: O(1)

- **LLEN key**: Get length of list
  - Returns: Integer length or 0 if key doesn't exist
  - Time complexity: O(1)

- **LRANGE key start stop**: Get elements from list by index range
  - Negative indices count from end (-1 is last element)
  - Returns: Array of elements
  - Time complexity: O(S+N) where S is start offset, N is number of elements

- **LINDEX key index**: Get element at index
  - Returns: Bulk string (element) or null if index out of range
  - Time complexity: O(N) where N is distance from nearest end

- **LSET key index element**: Set element at index
  - Returns: "OK" or error if index out of range
  - Time complexity: O(N) where N is distance from nearest end

- **LINSERT key BEFORE|AFTER pivot element**: Insert element before/after pivot
  - Returns: Integer new length or -1 if pivot not found
  - Time complexity: O(N) where N is number of elements

- **LREM key count element**: Remove elements matching value
  - count > 0: Remove from head
  - count < 0: Remove from tail
  - count = 0: Remove all occurrences
  - Returns: Integer number of elements removed
  - Time complexity: O(N) where N is list length

- **LTRIM key start stop**: Trim list to specified range
  - Returns: "OK"
  - Time complexity: O(N) where N is number of elements removed

- **RPOPLPUSH source destination**: Atomically pop from source, push to destination
  - Returns: Bulk string (popped element) or null if source empty
  - Time complexity: O(1)

### 3.5 Hash Operations

#### FR-3.5.1: Hash Data Structure
- Hashes MUST be maps of string fields to string values
- Hashes MUST support efficient field-level operations

#### FR-3.5.2: Hash Commands
The system MUST support:

- **HSET key field value [field value ...]**: Set hash field(s)
  - Returns: Integer number of fields added (not updated)
  - Time complexity: O(N) where N is number of fields

- **HGET key field**: Get hash field value
  - Returns: Bulk string (value) or null if field doesn't exist
  - Time complexity: O(1)

- **HDEL key field [field ...]**: Delete hash field(s)
  - Returns: Integer number of fields deleted
  - Time complexity: O(N) where N is number of fields

- **HEXISTS key field**: Check if hash field exists
  - Returns: Integer 1 if exists, 0 otherwise
  - Time complexity: O(1)

- **HGETALL key**: Get all fields and values
  - Returns: Array alternating field, value pairs
  - Time complexity: O(N) where N is number of fields

- **HKEYS key**: Get all field names
  - Returns: Array of field names
  - Time complexity: O(N) where N is number of fields

- **HVALS key**: Get all values
  - Returns: Array of values
  - Time complexity: O(N) where N is number of fields

- **HLEN key**: Get number of fields
  - Returns: Integer count or 0 if key doesn't exist
  - Time complexity: O(1)

- **HINCRBY key field increment**: Increment hash field by integer
  - Returns: Integer new value
  - Time complexity: O(1)

- **HINCRBYFLOAT key field increment**: Increment hash field by float
  - Returns: Bulk string (new value as decimal)
  - Time complexity: O(1)

- **HMSET key field value [field value ...]**: Set multiple hash fields (deprecated, use HSET)
  - Returns: "OK"
  - Time complexity: O(N) where N is number of fields

- **HMGET key field [field ...]**: Get multiple hash fields
  - Returns: Array of values (null for non-existent fields)
  - Time complexity: O(N) where N is number of fields

### 3.6 Set Operations

#### FR-3.6.1: Set Data Structure
- Sets MUST be unordered collections of unique strings
- Sets MUST support efficient membership testing

#### FR-3.6.2: Set Commands
The system MUST support:

- **SADD key member [member ...]**: Add member(s) to set
  - Returns: Integer number of members added (not already present)
  - Time complexity: O(N) where N is number of members

- **SREM key member [member ...]**: Remove member(s) from set
  - Returns: Integer number of members removed
  - Time complexity: O(N) where N is number of members

- **SMEMBERS key**: Get all members
  - Returns: Array of members
  - Time complexity: O(N) where N is number of members

- **SISMEMBER key member**: Check membership
  - Returns: Integer 1 if member exists, 0 otherwise
  - Time complexity: O(1)

- **SCARD key**: Get cardinality (size)
  - Returns: Integer count or 0 if key doesn't exist
  - Time complexity: O(1)

- **SRANDMEMBER key [count]**: Get random member(s)
  - Returns: Bulk string (single member) or array (multiple members)
  - Time complexity: O(N) where N is absolute value of count

- **SPOP key [count]**: Remove and return random member(s)
  - Returns: Bulk string (single member) or array (multiple members)
  - Time complexity: O(N) where N is count

- **SMOVE source destination member**: Move member from source to destination
  - Returns: Integer 1 if moved, 0 if member not in source
  - Time complexity: O(1)

#### FR-3.6.3: Set Operations
The system MUST support:

- **SUNION key [key ...]**: Union of sets
  - Returns: Array of members
  - Time complexity: O(N) where N is total members in all sets

- **SINTER key [key ...]**: Intersection of sets
  - Returns: Array of members
  - Time complexity: O(N*M) worst case where N is smallest set, M is number of sets

- **SDIFF key [key ...]**: Difference of sets (first set minus others)
  - Returns: Array of members
  - Time complexity: O(N) where N is total members in all sets

- **SUNIONSTORE destination key [key ...]**: Store union in destination
  - Returns: Integer number of members in result
  - Time complexity: O(N) where N is total members

- **SINTERSTORE destination key [key ...]**: Store intersection in destination
  - Returns: Integer number of members in result
  - Time complexity: O(N*M) worst case

- **SDIFFSTORE destination key [key ...]**: Store difference in destination
  - Returns: Integer number of members in result
  - Time complexity: O(N) where N is total members

### 3.7 Sorted Set Operations

#### FR-3.7.1: Sorted Set Data Structure
- Sorted sets MUST be sets of members, each with an associated score (float)
- Members MUST be unique, scores MAY be duplicate
- Members MUST be ordered by score (ascending), then lexicographically

#### FR-3.7.2: Sorted Set Commands
The system MUST support:

- **ZADD key [NX|XX] [CH] [INCR] score member [score member ...]**: Add member(s) with score(s)
  - NX: Only add new members
  - XX: Only update existing members
  - CH: Return count of changed elements (added + updated)
  - INCR: Increment score (only one score-member pair allowed)
  - Returns: Integer number of elements added (or new score if INCR)
  - Time complexity: O(log N) for each member where N is set size

- **ZREM key member [member ...]**: Remove member(s)
  - Returns: Integer number of members removed
  - Time complexity: O(M*log N) where M is members removed, N is set size

- **ZSCORE key member**: Get score of member
  - Returns: Bulk string (score as decimal) or null if member doesn't exist
  - Time complexity: O(1)

- **ZRANK key member**: Get rank (0-based index) of member
  - Returns: Integer rank or null if member doesn't exist
  - Time complexity: O(log N)

- **ZREVRANK key member**: Get reverse rank
  - Returns: Integer rank or null
  - Time complexity: O(log N)

- **ZCARD key**: Get cardinality
  - Returns: Integer count or 0 if key doesn't exist
  - Time complexity: O(1)

- **ZCOUNT key min max**: Count members with score in range
  - Returns: Integer count
  - Time complexity: O(log N) where N is set size

- **ZRANGE key start stop [WITHSCORES]**: Get members by rank range
  - Returns: Array of members (or member-score pairs if WITHSCORES)
  - Time complexity: O(log N + M) where N is set size, M is number of elements

- **ZREVRANGE key start stop [WITHSCORES]**: Get members by reverse rank range
  - Returns: Array of members (or member-score pairs)
  - Time complexity: O(log N + M)

- **ZRANGEBYSCORE key min max [WITHSCORES] [LIMIT offset count]**: Get members by score range
  - Returns: Array of members (or member-score pairs)
  - Time complexity: O(log N + M) where M is number of elements

- **ZREMRANGEBYRANK key start stop**: Remove members by rank range
  - Returns: Integer number of members removed
  - Time complexity: O(log N + M) where M is number of members removed

- **ZREMRANGEBYSCORE key min max**: Remove members by score range
  - Returns: Integer number of members removed
  - Time complexity: O(log N + M) where M is number of members removed

- **ZINCRBY key increment member**: Increment member's score
  - Returns: Bulk string (new score as decimal)
  - Time complexity: O(log N)

### 3.8 Expiration Operations

#### FR-3.8.1: TTL Support
The system MUST support:

- **EXPIRE key seconds**: Set expiration in seconds
  - Returns: Integer 1 if timeout set, 0 if key doesn't exist
  - Time complexity: O(1)

- **PEXPIRE key milliseconds**: Set expiration in milliseconds
  - Returns: Integer 1 if timeout set, 0 if key doesn't exist
  - Time complexity: O(1)

- **EXPIREAT key timestamp**: Set expiration at absolute Unix timestamp (seconds)
  - Returns: Integer 1 if timeout set, 0 if key doesn't exist
  - Time complexity: O(1)

- **PEXPIREAT key timestamp**: Set expiration at absolute Unix timestamp (milliseconds)
  - Returns: Integer 1 if timeout set, 0 if key doesn't exist
  - Time complexity: O(1)

- **TTL key**: Get remaining time to live in seconds
  - Returns: Integer seconds, -1 if no expiration, -2 if key doesn't exist
  - Time complexity: O(1)

- **PTTL key**: Get remaining time to live in milliseconds
  - Returns: Integer milliseconds, -1 if no expiration, -2 if key doesn't exist
  - Time complexity: O(1)

- **PERSIST key**: Remove expiration
  - Returns: Integer 1 if expiration removed, 0 if key doesn't exist or has no expiration
  - Time complexity: O(1)

#### FR-3.8.2: Expiration Behavior
- Expired keys MUST be automatically deleted
- Expiration MUST be checked:
  - **Lazy expiration**: On key access (GET, etc.)
  - **Active expiration**: Periodic background task (configurable frequency)
- Expired keys MUST NOT be returned to clients
- Expiration precision MUST be at least millisecond-level

### 3.9 Transaction Operations

#### FR-3.9.1: Basic Transactions
The system MUST support:

- **MULTI**: Start transaction block
  - Returns: "OK"
  - All subsequent commands are queued until EXEC

- **EXEC**: Execute all queued commands atomically
  - Returns: Array of command replies
  - All commands execute or none execute (atomicity)
  - Commands execute sequentially, no interleaving

- **DISCARD**: Discard queued commands
  - Returns: "OK"
  - Transaction is aborted, no commands execute

#### FR-3.9.2: Optimistic Locking
The system MUST support:

- **WATCH key [key ...]**: Watch key(s) for modifications
  - Returns: "OK"
  - If watched key is modified before EXEC, transaction is aborted
  - EXEC returns null if transaction was aborted due to WATCH

- **UNWATCH**: Unwatch all keys
  - Returns: "OK"
  - Clears all watched keys for current connection

#### FR-3.9.3: Transaction Semantics
- Transactions MUST be isolated (no interleaving with other clients)
- Transactions MUST be atomic (all or nothing)
- Transactions MUST NOT block other clients (except for watched keys)
- Commands that fail during execution MUST NOT abort the transaction (errors are returned in reply array)

### 3.10 Server Operations

#### FR-3.10.1: Server Information
The system MUST support:

- **PING [message]**: Test connectivity
  - Returns: "PONG" or echo of message if provided
  - Time complexity: O(1)

- **INFO [section]**: Get server information
  - Returns: Bulk string with server statistics
  - Sections: server, clients, memory, persistence, stats, replication, cpu, commandstats, cluster, keyspace
  - Time complexity: O(1)

- **TIME**: Get server time
  - Returns: Array [seconds, microseconds] as Unix timestamp
  - Time complexity: O(1)

- **DBSIZE**: Get number of keys in current database
  - Returns: Integer count
  - Time complexity: O(1)

#### FR-3.10.2: Server Control
The system MUST support:

- **FLUSHDB [ASYNC]**: Clear current database
  - ASYNC: Perform asynchronously
  - Returns: "OK"
  - Time complexity: O(N) where N is number of keys

- **FLUSHALL [ASYNC]**: Clear all databases
  - ASYNC: Perform asynchronously
  - Returns: "OK"
  - Time complexity: O(N) where N is total keys

- **SAVE**: Synchronously save database to disk
  - Returns: "OK"
  - Blocks until save completes
  - Time complexity: O(N) where N is number of keys

- **BGSAVE [SCHEDULE]**: Asynchronously save database to disk
  - Returns: "Background saving started" or "Background saving already in progress"
  - SCHEDULE: Schedule save if one already in progress
  - Time complexity: O(N) but non-blocking

- **LASTSAVE**: Get timestamp of last successful save
  - Returns: Integer Unix timestamp
  - Time complexity: O(1)

- **SHUTDOWN [SAVE|NOSAVE]**: Shutdown server
  - SAVE: Save before shutdown (default)
  - NOSAVE: Don't save before shutdown
  - Closes all connections and exits

- **CONFIG GET parameter**: Get configuration parameter
  - Returns: Array of parameter-value pairs
  - Time complexity: O(1)

- **CONFIG SET parameter value**: Set configuration parameter
  - Returns: "OK" or error
  - Some parameters require restart
  - Time complexity: O(1)

- **CONFIG REWRITE**: Rewrite configuration file
  - Returns: "OK"
  - Writes current configuration to file
  - Time complexity: O(N) where N is number of parameters

---

## 4. Non-Functional Requirements

### 4.1 Performance Requirements

#### NFR-4.1.1: Latency Targets
- **P50 latency** for simple operations (GET, SET, INCR): < 1 millisecond
- **P95 latency** for simple operations: < 5 milliseconds
- **P99 latency** for simple operations: < 10 milliseconds
- **P99.9 latency** for simple operations: < 50 milliseconds

#### NFR-4.1.2: Throughput Targets
- System MUST handle at least **50,000 operations per second** for simple commands (GET/SET) on a single node
- System SHOULD handle at least **100,000 operations per second** for simple commands on modern hardware
- Throughput for complex operations (SORT, large LRANGE) may be lower

#### NFR-4.1.3: Scalability
- System MUST support datasets up to available RAM size
- System MUST support millions of keys efficiently
- System MUST handle thousands of concurrent connections

### 4.2 Reliability Requirements

#### NFR-4.2.1: Availability
- System MUST achieve **99.9% uptime** (excluding planned maintenance)
- System MUST handle graceful shutdown without data loss (when persistence enabled)
- System MUST recover automatically from crashes (when persistence enabled)

#### NFR-4.2.2: Data Integrity
- System MUST NOT corrupt data structures on disk
- System MUST detect and reject corrupted persistence files on startup
- System MUST provide clear error messages for corruption scenarios

#### NFR-4.2.3: Consistency
- Single-node operations MUST be strongly consistent
- Replication MUST provide eventual consistency (configurable synchronous mode)
- Transactions MUST be atomic and isolated

### 4.3 Resource Requirements

#### NFR-4.3.1: Memory
- System MUST efficiently use memory
- System MUST support configurable memory limits
- System MUST provide memory usage statistics

#### NFR-4.3.2: CPU
- System MUST be CPU-efficient for common operations
- Background tasks (snapshots, expiration) MUST not significantly impact latency

#### NFR-4.3.3: Disk
- System MUST support configurable persistence locations
- System MUST handle disk I/O errors gracefully
- System MUST support disk space monitoring

---

## 5. Protocol Requirements

### 5.1 Wire Protocol

#### PR-5.1.1: Protocol Standard
- System MUST support **RESP (Redis Serialization Protocol)** version 2 or later
- System SHOULD support **RESP3** for enhanced type information
- Protocol MUST be binary-safe (support arbitrary binary data)

#### PR-5.1.2: RESP2 Data Types
System MUST support:

- **Simple Strings**: `+<string>\r\n`
- **Simple Errors**: `-<error>\r\n`
- **Integers**: `:<number>\r\n`
- **Bulk Strings**: `$<length>\r\n<data>\r\n`
- **Arrays**: `*<count>\r\n<element1>...<elementN>`
- **Null Bulk String**: `$-1\r\n`
- **Null Array**: `*-1\r\n`

#### PR-5.1.3: RESP3 Data Types (Optional)
System SHOULD support:

- **Null**: `_\r\n`
- **Booleans**: `#t\r\n` or `#f\r\n`
- **Doubles**: `,<number>\r\n`
- **Big Numbers**: `(<number>\r\n`
- **Bulk Errors**: `!<length>\r\n<error>\r\n`
- **Verbatim Strings**: `=<length>\r\n<encoding>:<data>\r\n`
- **Maps**: `%<count>\r\n<key1><value1>...`
- **Sets**: `~<count>\r\n<element1>...`
- **Pushes**: `><count>\r\n<element1>...`

#### PR-5.1.4: Protocol Features
- Protocol MUST support **pipelining** (multiple commands without waiting for replies)
- Protocol MUST support **inline commands** for simple cases (legacy compatibility)
- Protocol MUST use CRLF (`\r\n`) as line terminator
- Protocol MUST handle partial messages (streaming)

### 5.2 Command Format

#### PR-5.2.1: Command Structure
- Commands MUST be sent as RESP arrays
- First element MUST be command name (case-insensitive)
- Subsequent elements MUST be arguments
- Command names MUST be case-insensitive

#### PR-5.2.2: Error Handling
- System MUST return appropriate error types for:
  - Unknown commands: `-ERR unknown command`
  - Wrong number of arguments: `-ERR wrong number of arguments`
  - Wrong data type: `-WRONGTYPE Operation against a key holding the wrong kind of value`
  - Out of range: `-ERR index out of range`
  - Syntax errors: `-ERR syntax error`

### 5.3 Client Handshake

#### PR-5.3.1: Protocol Negotiation
- System MUST support **HELLO** command for protocol version negotiation
- System MUST default to RESP2 if HELLO not used
- System MUST support authentication during handshake

#### PR-5.3.2: Authentication
- System MUST support **AUTH password** command
- System MUST support **AUTH username password** for ACL-based auth
- System MUST reject commands (except AUTH, HELLO, PING) until authenticated (if auth required)

---

## 6. Data Model Requirements

### 6.1 Data Types

#### DR-6.1.1: Supported Types
System MUST support the following data types:

1. **String**: Binary-safe string, up to 512 MB
2. **List**: Ordered collection of strings
3. **Hash**: Map of string fields to string values
4. **Set**: Unordered collection of unique strings
5. **Sorted Set**: Set of members with float scores, ordered by score

#### DR-6.1.2: Type Safety
- Operations MUST enforce type constraints
- Attempting wrong-type operation MUST return `WRONGTYPE` error
- Type information MUST be stored with each key

### 6.2 Key-Value Model

#### DR-6.2.1: Storage Model
- Each key MUST map to exactly one value (of any supported type)
- Keys MUST be unique within a database
- Values MUST be independent (no cross-key references)

#### DR-6.2.2: Metadata
Each key MUST store:
- Data type
- Expiration timestamp (if applicable)
- Value data

---

## 7. Persistence Requirements

### 7.1 Snapshot Persistence (RDB-like)

#### PER-7.1.1: Snapshot Format
- System MUST support point-in-time snapshots of entire dataset
- Snapshots MUST be stored in a binary format
- Snapshot format MUST be versioned
- Snapshots MUST be atomic (all-or-nothing)

#### PER-7.1.2: Snapshot Triggers
System MUST support:

- **Automatic snapshots**: Based on configurable rules:
  - Save if N keys changed in M seconds
  - Example: `save 900 1` (save if 1 key changed in 900 seconds)
- **Manual snapshots**: SAVE (synchronous) and BGSAVE (asynchronous)
- **Shutdown snapshots**: Automatic save on graceful shutdown

#### PER-7.1.3: Snapshot Process
- Snapshot creation MUST use copy-on-write or equivalent mechanism
- Snapshot MUST NOT block normal operations significantly
- Snapshot MUST handle large datasets efficiently
- Snapshot MUST be compressed (configurable)

#### PER-7.1.4: Snapshot Recovery
- System MUST load latest snapshot on startup (if available)
- System MUST verify snapshot integrity before loading
- System MUST provide clear error messages for corrupted snapshots

### 7.2 Append-Only File (AOF)

#### PER-7.2.1: AOF Format
- System MUST support logging all write operations to append-only file
- AOF MUST be human-readable (text format)
- AOF MUST support rewriting/compaction

#### PER-7.2.2: AOF Sync Policy
System MUST support:

- **always**: Fsync after every write (maximum durability, lowest performance)
- **everysec**: Fsync once per second (balanced)
- **no**: Let OS handle syncing (best performance, potential data loss)

#### PER-7.2.3: AOF Rewrite
- System MUST support background AOF rewriting
- Rewrite MUST produce equivalent but minimal AOF
- Rewrite MUST use copy-on-write or equivalent
- Rewrite MUST not block normal operations

#### PER-7.2.4: AOF Recovery
- System MUST replay AOF on startup (if enabled)
- System MUST handle partial/corrupted AOF gracefully
- System MUST support AOF repair tools

### 7.3 Persistence Configuration

#### PER-7.3.1: Persistence Modes
System MUST support:

- **No persistence**: Pure in-memory (fastest, no durability)
- **RDB only**: Periodic snapshots
- **AOF only**: Append-only log
- **RDB + AOF**: Both mechanisms (maximum durability)

#### PER-7.3.2: Durability Guarantees
System MUST document durability guarantees for each mode:

- **No persistence**: No durability (data lost on crash)
- **RDB only**: Data up to last snapshot (potential data loss window)
- **AOF always**: Maximum durability (fsync after every write)
- **AOF everysec**: Data up to last second (1 second data loss window)
- **RDB + AOF**: Maximum durability with point-in-time recovery

---

## 8. Replication Requirements

### 8.1 Replication Architecture

#### REP-8.1.1: Primary-Replica Model
- System MUST support one primary (master) and multiple replicas (slaves)
- Primary MUST accept writes
- Replicas MUST be read-only (by default)
- Replicas MUST maintain copy of primary's data

#### REP-8.1.2: Replication Setup
- System MUST support **REPLICAOF host port** command to configure replica
- System MUST support **REPLICAOF NO ONE** to promote replica to primary
- System MUST support replication authentication

### 8.2 Replication Synchronization

#### REP-8.2.1: Full Synchronization
- On initial connect, replica MUST perform full sync:
  1. Primary creates snapshot
  2. Primary sends snapshot to replica
  3. Replica loads snapshot
  4. Primary sends buffered commands during snapshot
  5. Replication stream continues

#### REP-8.2.2: Partial Synchronization
- System MUST support **PSYNC** for efficient reconnection:
  - Replica sends replication offset
  - Primary checks if offset in replication backlog
  - If available, send only missing commands
  - Otherwise, perform full sync

#### REP-8.2.3: Replication Stream
- Primary MUST send all write commands to replicas
- Replication MUST be asynchronous by default
- System MUST support **WAIT** command for synchronous replication (N replicas)

### 8.3 Replication Consistency

#### REP-8.3.1: Replication Lag
- System MUST track replication lag (offset difference)
- System MUST expose lag metrics
- System MUST handle replica disconnection gracefully

#### REP-8.3.2: Failover
- System MUST support manual failover (promote replica)
- System SHOULD support automatic failover (with sentinel/coordinator)
- Failover MUST minimize data loss

---

## 9. Memory Management Requirements

### 9.1 Memory Limits

#### MR-9.1.1: Max Memory
- System MUST support configurable maximum memory limit
- System MUST track memory usage
- System MUST enforce memory limits

### 9.2 Eviction Policies

#### MR-9.2.1: Supported Policies
System MUST support:

- **noeviction**: Return errors when memory limit reached (default)
- **allkeys-lru**: Evict least recently used keys
- **volatile-lru**: Evict least recently used keys with expiration
- **allkeys-lfu**: Evict least frequently used keys
- **volatile-lfu**: Evict least frequently used keys with expiration
- **allkeys-random**: Evict random keys
- **volatile-random**: Evict random keys with expiration
- **volatile-ttl**: Evict keys with shortest TTL

#### MR-9.2.2: Eviction Algorithm
- System MUST use approximate LRU/LFU (not exact) for efficiency
- System MUST sample keys for eviction (configurable sample size)
- System MUST evict keys when memory limit exceeded
- System MUST log eviction events

### 9.3 Memory Efficiency

#### MR-9.3.1: Data Structure Optimization
- System MUST use memory-efficient data structures
- System MUST support encoding optimizations (e.g., small integers, compressed strings)
- System MUST minimize memory overhead per key

---

## 10. Security Requirements

### 10.1 Authentication

#### SR-10.1.1: Password Authentication
- System MUST support password-based authentication
- System MUST support username-password authentication (ACL)
- System MUST hash passwords securely
- System MUST support authentication via AUTH command

#### SR-10.1.2: Connection Security
- System MUST bind to localhost by default
- System MUST support configurable bind addresses
- System MUST support TLS/SSL (optional, future requirement)

### 10.2 Access Control

#### SR-10.2.1: Command Restrictions
- System MUST support disabling specific commands
- System MUST support command renaming
- System MUST support read-only mode for replicas

#### SR-10.2.2: Key Namespace Protection
- System MUST support key pattern restrictions (future requirement)
- System MUST support database-level isolation

---

## 11. Observability Requirements

### 11.1 Logging

#### OR-11.1.1: Log Levels
System MUST support:

- **DEBUG**: Detailed information for debugging
- **INFO**: General informational messages
- **WARN**: Warning messages (non-critical issues)
- **ERROR**: Error messages (failures)

#### OR-11.1.2: Log Content
System MUST log:

- Server startup and shutdown
- Configuration changes
- Persistence events (snapshots, AOF rewrites)
- Replication events (sync, disconnection)
- Eviction events
- Errors and exceptions
- Slow commands (if enabled)

#### OR-11.1.3: Log Format
- Logs MUST be structured (JSON or key-value pairs)
- Logs MUST include timestamps
- Logs MUST include log level
- Logs MUST be configurable (file, stdout, syslog)

### 11.2 Metrics

#### OR-11.2.1: Server Metrics
System MUST expose:

- **Connections**: Current, total, rejected
- **Commands**: Total processed, per-command counts
- **Memory**: Used, peak, fragmentation
- **Keyspace**: Keys per database, expiration stats
- **Persistence**: Last save time, AOF size
- **Replication**: Role, offset, lag
- **CPU**: Usage, system/user time

#### OR-11.2.2: Latency Metrics
System MUST track:

- Command latency (P50, P95, P99, P99.9)
- Per-command latency histograms
- Slow command log (configurable threshold)

#### OR-11.2.3: Metrics Export
- System MUST provide metrics via INFO command
- System SHOULD support metrics export (Prometheus, StatsD, etc.)

### 11.3 Introspection

#### OR-11.3.1: Introspection Commands
System MUST support:

- **INFO**: Server statistics
- **MONITOR**: Stream all commands (debugging)
- **SLOWLOG**: Slow command log
- **CLIENT LIST**: List connected clients
- **CLIENT KILL**: Disconnect clients
- **MEMORY STATS**: Detailed memory statistics
- **COMMAND STATS**: Per-command statistics

---

## 12. Operational Requirements

### 12.1 Configuration

#### OPR-12.1.1: Configuration Sources
System MUST support:

- Configuration file (primary)
- Command-line arguments
- Environment variables
- Runtime configuration changes (CONFIG SET)

#### OPR-12.1.2: Configuration Parameters
System MUST support configuration for:

- Network: bind address, port, timeout, TCP backlog
- Memory: maxmemory, maxmemory-policy, databases
- Persistence: snapshot rules, AOF settings, sync policy
- Replication: replica settings, authentication
- Logging: level, destination, format
- Security: password, command restrictions

### 12.2 Startup and Shutdown

#### OPR-12.2.1: Startup
- System MUST load configuration on startup
- System MUST load persistence files (if available)
- System MUST start accepting connections after initialization
- System MUST provide clear error messages for startup failures

#### OPR-12.2.2: Shutdown
- System MUST support graceful shutdown (SHUTDOWN command)
- System MUST save data before shutdown (if persistence enabled)
- System MUST close all connections gracefully
- System MUST handle SIGTERM/SIGINT signals

### 12.3 Health Checks

#### OPR-12.3.1: Health Endpoints
- System MUST support PING command for health checks
- System SHOULD support HTTP health endpoint (optional)
- System MUST indicate readiness (after startup complete)

---

## 13. Performance Requirements

### 13.1 Latency Requirements

#### PR-13.1.1: Operation Latency
- Simple operations (GET, SET, INCR): < 1ms P50, < 5ms P95
- List operations (LPUSH, LPOP): < 1ms P50, < 5ms P95
- Hash operations (HSET, HGET): < 1ms P50, < 5ms P95
- Set operations (SADD, SISMEMBER): < 1ms P50, < 5ms P95
- Sorted set operations (ZADD, ZRANGE): < 2ms P50, < 10ms P95

### 13.2 Throughput Requirements

#### PR-13.2.1: Operation Throughput
- System MUST handle 50,000+ ops/sec for simple commands
- System SHOULD handle 100,000+ ops/sec on modern hardware
- Throughput MUST scale with number of CPU cores (if multi-threaded)

### 13.3 Scalability Requirements

#### PR-13.3.1: Dataset Size
- System MUST support datasets up to available RAM
- System MUST efficiently handle millions of keys
- System MUST support large values (up to 512 MB per key)

#### PR-13.3.2: Connection Scalability
- System MUST support thousands of concurrent connections
- System MUST handle connection churn efficiently

---

## 14. Reliability Requirements

### 14.1 Data Durability

#### RR-14.1.1: Crash Recovery
- System MUST recover data from persistence files after crash
- System MUST verify persistence file integrity
- System MUST handle corrupted persistence files gracefully

#### RR-14.1.2: Data Loss Windows
System MUST document data loss windows:

- No persistence: All data lost on crash
- RDB only: Data since last snapshot lost
- AOF always: Minimal data loss (last command if crash during write)
- AOF everysec: Up to 1 second of data lost

### 14.2 Fault Tolerance

#### RR-14.2.1: Error Handling
- System MUST handle network errors gracefully
- System MUST handle disk I/O errors gracefully
- System MUST handle memory allocation failures
- System MUST not crash on invalid client input

#### RR-14.2.2: Degraded Mode
- System MUST continue operating when persistence fails (if optional)
- System MUST provide clear error messages for failures
- System MUST log all errors

---

## 15. Extensibility Requirements

### 15.1 Command System

#### ER-15.1.1: Command Registration
- System architecture MUST support adding new commands
- Commands MUST follow consistent interface
- Commands MUST be registered at startup

#### ER-15.1.2: Module System (Future)
- System architecture SHOULD support dynamic modules
- Modules SHOULD be able to add data types
- Modules SHOULD be able to add commands

### 15.2 Data Type System

#### ER-15.2.1: Type Abstraction
- Data types MUST be abstracted behind interfaces
- New data types MUST be addable without core changes
- Type system MUST support efficient operations

---

## 16. Compatibility Requirements

### 16.1 Protocol Compatibility

#### CR-16.1.1: RESP Compatibility
- System MUST be compatible with RESP2 protocol
- System SHOULD be compatible with RESP3 protocol
- System MUST work with existing Redis clients (to extent possible)

### 16.2 Command Compatibility

#### CR-16.2.1: Command Semantics
- Commands MUST follow Redis command semantics where applicable
- Command arguments MUST match Redis format
- Command responses MUST match Redis format

#### CR-16.2.2: Behavioral Compatibility
- System behavior MUST be predictable and documented
- Edge cases MUST be handled consistently
- System MUST not break existing client assumptions unnecessarily

---

## 17. Testing Requirements

### 17.1 Unit Testing

#### TR-17.1.1: Coverage
- Core data structures MUST have unit tests
- Command implementations MUST have unit tests
- Protocol parsing MUST have unit tests
- Target: 80%+ code coverage

### 17.2 Integration Testing

#### TR-17.2.1: Test Scenarios
System MUST have integration tests for:

- Command execution end-to-end
- Persistence and recovery
- Replication synchronization
- Expiration behavior
- Eviction behavior
- Transaction behavior
- Error handling

### 17.3 Performance Testing

#### TR-17.3.1: Benchmarking
- System MUST include benchmark suite
- Benchmarks MUST cover common workloads
- Benchmarks MUST be runnable in CI/CD
- Performance regressions MUST be detectable

### 17.4 Stress Testing

#### TR-17.4.1: Load Testing
- System MUST be tested under high load
- System MUST be tested with large datasets
- System MUST be tested with many concurrent connections
- System MUST handle resource exhaustion gracefully

---

## 18. Deployment Requirements

### 18.1 Packaging

#### DR-18.1.1: Distribution
- System MUST be distributable as single binary (if applicable)
- System MUST include configuration file template
- System MUST include documentation

### 18.2 Containerization

#### DR-18.2.1: Docker Support
- System MUST have Dockerfile
- Container MUST support health checks
- Container MUST support configuration via environment variables
- Container MUST run as non-root user

### 18.3 System Integration

#### DR-18.3.1: Service Management
- System MUST support systemd service files
- System MUST support init.d scripts
- System MUST support graceful restarts

---

## Appendix A: Command Reference Summary

### A.1 Command Categories

**Keyspace:**
- DEL, EXISTS, KEYS, SCAN, RANDOMKEY, RENAME, RENAMENX, TYPE, SELECT, FLUSHDB, FLUSHALL

**Strings:**
- SET, GET, GETSET, MGET, MSET, MSETNX, STRLEN, APPEND
- INCR, INCRBY, DECR, DECRBY, INCRBYFLOAT

**Lists:**
- LPUSH, RPUSH, LPOP, RPOP, LLEN, LRANGE, LINDEX, LSET
- LINSERT, LREM, LTRIM, RPOPLPUSH

**Hashes:**
- HSET, HGET, HDEL, HEXISTS, HGETALL, HKEYS, HVALS, HLEN
- HINCRBY, HINCRBYFLOAT, HMSET, HMGET

**Sets:**
- SADD, SREM, SMEMBERS, SISMEMBER, SCARD, SRANDMEMBER, SPOP, SMOVE
- SUNION, SINTER, SDIFF, SUNIONSTORE, SINTERSTORE, SDIFFSTORE

**Sorted Sets:**
- ZADD, ZREM, ZSCORE, ZRANK, ZREVRANK, ZCARD, ZCOUNT
- ZRANGE, ZREVRANGE, ZRANGEBYSCORE, ZREMRANGEBYRANK, ZREMRANGEBYSCORE, ZINCRBY

**Expiration:**
- EXPIRE, PEXPIRE, EXPIREAT, PEXPIREAT, TTL, PTTL, PERSIST

**Transactions:**
- MULTI, EXEC, DISCARD, WATCH, UNWATCH

**Server:**
- PING, INFO, TIME, DBSIZE, SAVE, BGSAVE, LASTSAVE, SHUTDOWN
- CONFIG GET, CONFIG SET, CONFIG REWRITE

**Replication:**
- REPLICAOF, PSYNC, WAIT

**Connection:**
- AUTH, HELLO, QUIT

**Introspection:**
- MONITOR, SLOWLOG, CLIENT LIST, CLIENT KILL, MEMORY STATS, COMMAND STATS

### A.2 Time Complexity Reference

- O(1): GET, SET, INCR, HSET, HGET, SADD, SISMEMBER, ZADD, ZSCORE
- O(log N): ZRANGE, ZRANK, sorted set operations
- O(N): DEL (multiple keys), LRANGE, HGETALL, SMEMBERS, KEYS
- O(N+M): Set operations (union, intersection, difference)

---

## Appendix B: Configuration Reference

### B.1 Network Configuration

```
bind 127.0.0.1
port 6379
timeout 0
tcp-backlog 511
tcp-keepalive 300
```

### B.2 Memory Configuration

```
maxmemory <bytes>
maxmemory-policy noeviction
maxmemory-samples 5
databases 16
```

### B.3 Persistence Configuration

```
save <seconds> <changes>
stop-writes-on-bgsave-error yes
rdbcompression yes
rdbchecksum yes
dbfilename dump.rdb
dir ./

appendonly no
appendfilename "appendonly.aof"
appendfsync everysec
no-appendfsync-on-rewrite no
auto-aof-rewrite-percentage 100
auto-aof-rewrite-min-size 64mb
```

### B.4 Replication Configuration

```
replicaof <masterip> <masterport>
masterauth <password>
replica-serve-stale-data yes
replica-read-only yes
```

### B.5 Security Configuration

```
requirepass <password>
rename-command FLUSHDB ""
rename-command FLUSHALL ""
```

### B.6 Logging Configuration

```
loglevel notice
logfile ""
syslog-enabled no
slowlog-log-slower-than 10000
slowlog-max-len 128
```

---

## Appendix C: Error Codes

### C.1 Standard Error Prefixes

- `ERR`: Generic error
- `WRONGTYPE`: Wrong data type operation
- `NOAUTH`: Authentication required
- `NOPERM`: Permission denied
- `NOSCRIPT`: Script not found
- `BUSY`: Server busy (script execution)
- `MASTERDOWN`: Master unavailable
- `READONLY`: Replica is read-only

---

## Document History

| Version | Date | Author | Changes |
|---------|------|--------|---------|
| 1.0 | 2026-02-10 | Requirements Team | Initial specification |

---

**End of Requirements Specification**
