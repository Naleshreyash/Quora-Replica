


# High-Scale Q&A Platform Backend (Quora Replica)

## 📖 Project Overview

This is a high-performance, scalable backend API for a social Q&A platform similar to Quora. It is engineered to handle **read-heavy workloads** and **high-concurrency interactions** (voting, commenting, feed generation).

This system uses  **Bloom Filters for feed deduplication**, **Redis ZSets for trending algorithms**, and **Event-Driven Architecture** to decouple write operations from analytics.

---

## 🚀 Key Features & Engineering Optimizations

### 1. Hybrid Feed Generation Engine

* **Problem:** Generating unique feeds for users in real-time is expensive (`O(N)` DB reads).
* **Solution:** Implemented a **Bucket Pattern** combining:
* **Topic Buckets:** Personalized content based on user interest graphs.
* **Trending Buckets:** Global viral content ranked by time-decay algorithms using **Redis ZSets**.


* **Optimization:** Used **Redisson Bloom Filters** to track "seen" posts with `O(1)` space complexity, preventing duplicate content in infinite scroll without querying the database.

### 2. Event-Driven Architecture

* **Decoupling:** Utilized `ApplicationEventPublisher` and `@TransactionalEventListener` to handle side effects (e.g., updating vote counts, analytics, and notifications) asynchronously.
* **Reliability:** Ensures that core business logic (e.g., posting an answer) remains non-blocking and resilient to auxiliary service failures.

### 3. High-Performance Data Access

* **N+1 Solution:** Eliminated Hibernate N+1 query issues using JPA `@EntityGraph` for eager fetching of nested associations (Answers -> Comments -> Authors).
* **Schema Optimization:** Stored polymorphic metadata (Education, Employment, Location) as JSON in MySQL using custom `AttributeConverter`, reducing table joins by 40%.


---

## 🛠️ Tech Stack

* **Core Framework:** Java 17, Spring Boot 3
* **Database:** MySQL 8.0 (Hibernate/JPA)
* **Caching** Redis (Redisson Client) for Feed Ranking, Bloom Filters, and Session caching.
* **Testing:** k6 (Load Testing)
* **Tools:** Maven, Git

---

## 🏗️ System Architecture

### Feed Flow

1. **Write Path:** When a user posts a question/answer, an event is fired.
2. **Fan-Out:** The system calculates a "Trending Score" based on interactions and pushes IDs to Redis ZSets.
3. **Read Path:**
* Client requests feed.
* System fetches candidates from Redis (Topics + Global).
* **Bloom Filter Check:** Filters out IDs present in the user's "Seen" filter.
* **Hydration:** Fetches actual content for remaining IDs from MySQL (optimized with batching).
* **Response:** Returns paginated JSON.



---


---

## 💻 Getting Started

### Prerequisites

* Java 17+
* MySQL running on port `3306`
* Redis running on port `6379`

### Installation

1. **Clone the repository**
```bash
git clone https://github.com/your-username/quora-replica.git
cd quora-replica

```


2. **Configure Database**
Update `src/main/resources/application.yaml` with your credentials:
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/quora_db
    username: your_user
    password: your_password
  data:
    redis:
      host: localhost
      port: 6379

```


3. **Build and Run**
```bash
./mvnw clean install
./mvnw spring-boot:run

```







## 🤝 Contribution

1. Fork the Project
2. Create your Feature Branch (`git checkout -b feature/AmazingFeature`)
3. Commit your Changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the Branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

---

## 📝 License

Distributed under the MIT License. See `LICENSE` for more information.

---

### 📬 Contact

**Shreyash Nale** - [LinkedIn](https://www.linkedin.com/in/shreyash-nale) 
