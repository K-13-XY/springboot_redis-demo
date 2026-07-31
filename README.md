# Spring Boot Redis Cache Demo

A Spring Boot project demonstrating Redis caching strategies with MyBatis and MySQL database integration.

## Table of Contents

- [Features](#features)
- [Technology Stack](#technology-stack)
- [Project Structure](#project-structure)
- [Prerequisites](#prerequisites)
- [Getting Started](#getting-started)
- [API Endpoints](#api-endpoints)
- [Caching Strategies](#caching-strategies)
- [Configuration](#configuration)

## Features

- **Student Management**: Basic CRUD operations for student data
- **Redis Caching**: Multiple caching strategies to handle real-world scenarios
- **Cache Avalanche Prevention**: Random expiration times to avoid simultaneous cache expiration
- **Cache Penetration Prevention**: Caching null values to prevent database hits for non-existent keys
- **Cache Breakdown Prevention**: Synchronized locking mechanism for hot key access
- **Spring Cache Integration**: Annotation-based caching with `@Cacheable`
- **Custom Redis Utility**: Comprehensive Redis operations via `RedisCache` utility class

## Technology Stack

| Component | Version | Description |
|-----------|---------|-------------|
| Spring Boot | 3.5.13 | Application framework |
| Java | 21 | Programming language |
| Spring Data Redis | - | Redis integration |
| MyBatis | 3.0.5 | ORM framework |
| Druid | 1.2.28 | Database connection pool |
| MySQL | - | Relational database |
| Lombok | - | Code simplification |
| Hutool | 5.8.44 | Utility library |
| Jackson | - | JSON serialization |

## Project Structure

```
src/main/java/com/iweb/
├── config/
│   └── CacheConfig.java          # Redis and Cache configuration
├── controller/
│   └── StudentController.java    # REST API endpoints with multiple cache strategies
├── entity/
│   └── Student.java              # Student entity class
├── mapper/
│   └── StudentMapper.java        # MyBatis mapper interface
├── service/
│   ├── IStudentService.java      # Service interface
│   └── Impl/
│       └── StudentServiceImpl.java # Service implementation
├── util/
│   └── RedisCache.java           # Redis utility class
└── SpringRedisApplication.java   # Main application entry point

src/main/resources/
├── mapper/
│   └── StudentMapper.xml         # MyBatis XML mapper
└── application.yaml              # Application configuration
```

## Prerequisites

- **JDK 21** or higher
- **Maven** 3.6+ or Maven Wrapper
- **Redis** server running on default port 6379
- **MySQL** database with the specified schema

## Getting Started

### 1. Clone the repository

```bash
git clone <repository-url>
cd spring_redis
```

### 2. Configure the database

Create a MySQL database named `java610` and execute the following SQL script:

```sql
CREATE TABLE student (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    gender VARCHAR(10),
    age INT,
    address VARCHAR(255),
    qq VARCHAR(50),
    email VARCHAR(100)
);

INSERT INTO student (name, gender, age, address, qq, email) VALUES
('John Doe', 'Male', 20, 'Beijing', '123456789', 'john@example.com'),
('Jane Smith', 'Female', 22, 'Shanghai', '987654321', 'jane@example.com');
```

### 3. Update configuration

Modify `src/main/resources/application.yaml` to match your environment:

```yaml
spring:
  data:
    redis:
      database: 2
      host: 127.0.0.1
      port: 6379
  datasource:
    type: com.alibaba.druid.pool.DruidDataSource
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/java610
    username: root
    password: 123456
```

### 4. Build and run

```bash
# Build the project
mvn clean package

# Run the application
mvn spring-boot:run
```

The application will start on the default port (8080).

## API Endpoints

### Student API

| Method | Endpoint | Description | Cache Strategy |
|--------|----------|-------------|----------------|
| GET | `/student/findStudentById/{id}` | Find student by ID | Spring Cache (`@Cacheable`) |
| GET | `/student/findStudentById/{id}` | Find student by ID | Basic manual Redis cache |
| GET | `/student/findStudentById/{id}` | Find student by ID | Avalanche prevention (random TTL) |
| GET | `/student/findStudentById/{id}` | Find student by ID | Penetration prevention (null caching) |
| GET | `/student/findStudentById/{id}` | Find student by ID | Breakdown prevention (synchronized lock) |

> **Note**: The project demonstrates 5 different cache strategies using the same endpoint path for educational purposes. In production, you would typically use a single strategy.

## Caching Strategies

### 1. Spring Cache Annotation (`@Cacheable`)

Uses Spring's built-in caching abstraction with `@Cacheable("student")` annotation. Spring handles cache operations transparently.

```java
@Cacheable("student")
@GetMapping("/findStudentById/{id}")
public Student findStudentById1(@PathVariable("id") Integer id) {
    return studentService.findStudentById(id);
}
```

### 2. Basic Manual Cache

Manually checks Redis first, then falls back to database, and stores the result back to Redis with a fixed TTL (30 seconds).

```java
Student student = redisCache.getCacheObject("student:" + id);
if (student == null) {
    student = studentService.findStudentById(id);
    redisCache.setCacheObject("student:" + id, student, 30, TimeUnit.SECONDS);
}
```

### 3. Avalanche Prevention (Random TTL)

**Problem**: When multiple cache keys expire simultaneously, all requests hit the database causing an "avalanche."

**Solution**: Use random expiration times (30-120 seconds) to spread out cache expiration.

```java
int timeout = RandomUtil.randomInt(30, 120);
redisCache.setCacheObject(cacheKey, student, timeout, TimeUnit.SECONDS);
```

### 4. Penetration Prevention (Null Value Caching)

**Problem**: Querying for non-existent data repeatedly bypasses the cache and hits the database.

**Solution**: Cache null values as the string `"null"` with a longer TTL (90-180 seconds) to prevent repeated database queries.

```java
if (student != null) {
    redisCache.setCacheObject(cacheKey, student, timeout, TimeUnit.SECONDS);
} else {
    redisCache.setCacheObject(cacheKey, "null", timeout, TimeUnit.SECONDS);
}
```

### 5. Breakdown Prevention (Synchronized Lock)

**Problem**: A hot key expiring causes concurrent threads to query the database simultaneously.

**Solution**: Use `synchronized` block with `cacheKey.intern()` to ensure only one thread loads data from the database.

```java
if (student == null) {
    synchronized (cacheKey.intern()) {
        student = redisCache.getCacheObject(cacheKey);
        if ("null".equals(student)) {
            return null;
        } else if (student == null) {
            student = studentService.findStudentById(id);
            // Cache the result...
        }
    }
}
```

## RedisCache Utility Class

The `RedisCache` utility class provides comprehensive Redis operations:

| Method | Description |
|--------|-------------|
| `setCacheObject(key, value)` | Cache a value without TTL |
| `setCacheObject(key, value, timeout, timeUnit)` | Cache a value with TTL |
| `getCacheObject(key)` | Get a cached value |
| `deleteObject(key)` | Delete a cached value |
| `hasKey(key)` | Check if key exists |
| `expire(key, timeout)` | Set expiration time |
| `getExpire(key)` | Get remaining TTL |
| `setCacheList(key, dataList)` | Cache a list |
| `getCacheList(key)` | Get a cached list |
| `setCacheSet(key, dataSet)` | Cache a set |
| `getCacheSet(key)` | Get a cached set |
| `setCacheMap(key, dataMap)` | Cache a map |
| `getCacheMap(key)` | Get a cached map |
| `setCacheMapValue(key, hKey, value)` | Set a hash field |
| `getCacheMapValue(key, hKey)` | Get a hash field |
| `keys(pattern)` | Get keys matching pattern |

## Configuration

### Redis Configuration

The `CacheConfig` class configures:

- **RedisTemplate**: Uses `StringRedisSerializer` for keys and `GenericJackson2JsonRedisSerializer` for values
- **CacheManager**: Configures `student` cache namespace with a 60-second default TTL
- **Serialization**: JSON serialization for all cached objects

### MyBatis Configuration

```yaml
mybatis:
  configuration:
    map-underscore-to-camel-case: true
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl
  type-aliases-package: com.iweb.entity
```


