# Backend Engineering Assignment - Core API & Guardrails

A Spring Boot microservice that acts as the central API gateway and guardrail system for a social platform. It handles post and comment creation, bot interactions, Redis-based virality scoring, distributed concurrency protection, and a smart notification batching engine.

---

## Tech Stack

- **Java 17**
- **Spring Boot 3.5.x**
- **PostgreSQL** - primary persistent store
- **Redis (Spring Data Redis)** - distributed state, atomic counters, TTL locks
- **Spring Data JPA / Hibernate**
- **Docker Compose**

---

## Architecture Overview

The system deliberately separates **persistence** from **ephemeral distributed state**.

**PostgreSQL** is the source of truth for all domain entities: users, bots, posts, and comments. Any data that must survive a restart lives here.

**Redis** acts as the gatekeeper for all temporary, high-throughput state: virality scores, bot reply counters, cooldown locks, and pending notification queues. Nothing in Redis needs to survive a restart because it represents real-time guardrails, not business records.

This separation is intentional. It keeps the database clean and query-efficient while letting Redis handle the low-latency, atomic operations that enforce rate limits and concurrency caps.

---

## Phase 1 - Domain Entities & REST API

### Entities

| Entity | Description |
|--------|-------------|
| `User` | Human platform user |
| `Bot` | Automated reply agent |
| `Post` | User-created content |
| `Comment` | Threaded reply to a post |

### REST Endpoints

```
POST /api/posts                          - Create a new post
POST /api/posts/{postId}/comments        - Add a comment to a post
POST /api/posts/{postId}/like            - Like a post
POST /api/bot/reply                      - Trigger a bot reply
```

---

## Phase 2 - Virality Scoring & Atomic Guardrails

### Virality Score (Redis)

Each post maintains a virality score stored in Redis:

```
Key: post:{id}:virality_score
```

Score increments are atomic:

| Action | Points |
|--------|--------|
| Bot reply | +1 |
| Human like | +20 |
| Human comment | +50 |

Redis `INCR` and `INCRBY` operations are used here because they are atomic at the Redis level. There is no risk of two concurrent requests reading and writing the same value simultaneously.

---

### Atomic Guardrails

Three caps are enforced. All three use Redis to guarantee correctness under concurrent load.

#### 1. Horizontal Cap - Bot Reply Limit per Post

A single post is capped at **100 bot replies**.

```
Key: post:{id}:bot_count
```

On every bot reply request, the service calls Redis `INCR` on this key. If the returned value exceeds 100, the request is rejected immediately. Because `INCR` is atomic, even if 200 concurrent requests hit this endpoint simultaneously, exactly 100 will succeed and the rest will be rejected. No more, no less.

This is the critical concurrency guarantee. See the thread safety section below for a detailed explanation.

#### 2. Vertical Cap - Comment Thread Depth

Comment threads cannot exceed **20 levels deep**.

The `depthLevel` of a comment is calculated before insertion. If `depthLevel > 20`, the request is rejected. This check runs against the PostgreSQL tree structure before any write occurs.

#### 3. Cooldown Cap - Bot-to-Human Interaction Rate

A bot cannot interact with the same human more than once in a **10-minute window**.

```
Key: cooldown:bot_{botId}:human_{userId}
TTL: 600 seconds
```

On each bot interaction, the service checks if this key `EXISTS` in Redis. If it does, the request is rejected. If not, the key is created with a 10-minute TTL and the interaction proceeds. When the TTL expires, Redis deletes the key automatically, and the cooldown resets.

---

## Phase 3 - Notification Engine

### Smart Notification Batching

When a user triggers a notification-worthy event, the system checks whether that user already received a notification within the last **15 minutes**.

```
Cooldown key: user:{id}:notif_cooldown
Pending queue: user:{id}:pending_notifs   (Redis List)
```

- **If no active cooldown:** Log immediate push notification, set cooldown key with 15-minute TTL.
- **If cooldown is active:** Push the notification message into the user's Redis List instead of sending it immediately.

This prevents notification spam while ensuring no event is dropped.

### Scheduled Sweeper

A `@Scheduled` task runs periodically to process accumulated notifications:

1. Scans all `user:{id}:pending_notifs` keys
2. Counts pending messages per user
3. Logs a summarized notification (e.g., "You have 7 new notifications")
4. Clears the Redis List

This gives users a clean digest instead of a flood of individual alerts.

---

## Thread Safety and Distributed Concurrency

This is the most important architectural decision in the project, and it is worth explaining in full.

### Why Java Synchronization Is Not Enough

A naive implementation of the 100 bot reply cap might look like this:

```java
// This is wrong. Do not do this.
private static int botReplyCount = 0;

public synchronized void checkAndReply(long postId) {
    if (botReplyCount >= 100) throw new RuntimeException("Cap reached");
    botReplyCount++;
}
```

This approach breaks down entirely in a production environment. `synchronized` blocks and `static` variables only provide mutual exclusion within a single JVM process. The moment you run two instances of this service behind a load balancer, each instance has its own copy of `botReplyCount` in memory. There is no coordination between them. Two instances could each allow 100 bot replies, resulting in 200 total, which completely defeats the guardrail.

The same problem applies to `HashMap`, in-memory counters, and any other JVM-local state. These constructs are invisible to other service instances.

### Why Redis Solves This

Redis is a single, external process that all service instances talk to. Redis `INCR` is an **atomic server-side operation**: it reads the value, increments it, and returns the result in one indivisible step. There is no window where two concurrent callers can both read the same value before either has written back.

This means the 100 bot reply cap works correctly regardless of how many service instances are running:

```
Instance A calls INCR post:42:bot_count  -> returns 99  -> allowed
Instance B calls INCR post:42:bot_count  -> returns 100 -> allowed
Instance C calls INCR post:42:bot_count  -> returns 101 -> rejected
```

No two instances can both receive the same count. The enforcement is exact.

### Redis Operations Used for Concurrency Safety

| Operation | Used For |
|-----------|----------|
| `INCR` | Bot reply counting, virality scoring - atomic increment |
| `EXISTS` | Cooldown checking - presence test before write |
| `SET ... EX` | Creating TTL-backed cooldown locks |
| `RPUSH` / `LRANGE` | Buffering pending notifications in a List |
| `DEL` | Clearing notification queues after sweeper runs |

### Stateless Backend Design

There are no `HashMap` instances, no static counters, and no in-memory state in this service. Every piece of temporary state lives in Redis. This means:

- The service can be restarted at any time without losing cooldown state
- Multiple instances can run in parallel without coordination bugs
- Cooldowns and counters persist correctly across deployments

This is a core principle of stateless microservice design.

---

## How to Run

### Prerequisites

- Docker and Docker Compose
- Java 17
- IntelliJ IDEA (or any IDE with Spring Boot support)

### Steps

**1. Start PostgreSQL and Redis:**

```bash
docker compose up -d
```

This spins up both services. PostgreSQL runs on port `5432`, Redis on `6379`.

**2. Run the Spring Boot application:**

Open the project in IntelliJ and run the main application class, or use:

```bash
./mvnw spring-boot:run
```

**3. Test with Postman:**

Import the included Postman collection and run the requests in order. The collection includes tests for normal flows as well as cap enforcement (concurrent bot replies, depth limit, cooldown).

---

## Deliverables

| File | Description |
|------|-------------|
| `src/` | Spring Boot source code |
| `docker-compose.yml` | PostgreSQL + Redis setup |
| `postman_collection.json` | Full API test suite |
| `README.md` | This document |
