

[![Contributors](https://img.shields.io/github/contributors/yuhhz52/enrgy_tracker.svg?style=for-the-badge)](https://github.com/yuhhz52/enrgy_tracker/graphs/contributors)
[![Forks](https://img.shields.io/github/forks/yuhhz52/enrgy_tracker.svg?style=for-the-badge)](https://github.com/yuhhz52/enrgy_tracker/network/members)
[![Stargazers](https://img.shields.io/github/stars/yuhhz52/enrgy_tracker.svg?style=for-the-badge)](https://github.com/yuhhz52/enrgy_tracker/stargazers)
[![Issues](https://img.shields.io/github/issues/yuhhz52/enrgy_tracker.svg?style=for-the-badge)](https://github.com/yuhhz52/enrgy_tracker/issues)
[![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)



  


# ⚡ Energy Tracker

Hệ thống theo dõi điện năng tiêu thụ, cảnh báo vượt ngưỡng và gợi ý tiết kiệm điện bằng AI chạy cục bộ.   
Xây dựng theo kiến trúc Spring Boot microservices.   
[Báo lỗi](https://github.com/yuhhz52/enrgy_tracker/issues/new?labels=bug) · [Đề xuất tính năng](https://github.com/yuhhz52/enrgy_tracker/issues/new?labels=enhancement)



Mục lục

1. [About The Project](#about-the-project)
   - [Kiến trúc](#kiến-trúc)
   - [Built With](#built-with)
2. [Getting Started](#getting-started)
   - [Prerequisites](#prerequisites)
   - [Installation](#installation)
3. [Usage](#usage)
4. [Known issues](#known-issues)
5. [Roadmap](#roadmap)
6. [Contributing](#contributing)
7. [License](#license)
8. [Contact](#contact)
9. [Acknowledgments](#acknowledgments)



## About The Project

Energy Tracker thu thập số liệu điện của thiết bị, lưu chuỗi thời gian, tổng hợp mức tiêu thụ theo người dùng, gửi email khi vượt ngưỡng và dùng mô hình ngôn ngữ cục bộ để viết nhận xét cùng mẹo tiết kiệm điện.

Luồng dữ liệu:

1. **Ingestion** nhận bản ghi tiêu thụ (hoặc bộ mô phỏng nội bộ) và đẩy sự kiện lên Kafka topic `energy-usage`.
2. **Usage** đọc topic đó, ghi điểm đo vào InfluxDB, rồi mỗi 10 giây cộng điện của 1 giờ gần nhất theo từng người dùng.
3. Nếu tổng vượt `energyAlertingThreshold` và người dùng bật `alerting`, Usage phát sự kiện lên topic `energy-alerts`.
3. **Alert** nhận sự kiện, gửi email qua Mailpit và lưu trạng thái gửi vào bảng `alert`.
4. **Insight** lấy tổng điện 3 ngày gần nhất từ Usage và hỏi Ollama (`qwen2.5:1.5b`) để trả về tổng quan hoặc 3 mẹo tiết kiệm.

([về đầu trang](#readme-top))

### Kiến trúc

```mermaid
flowchart LR
  Client[Client / Simulator] --> Gateway[API Gateway :9000]
  Keycloak[Keycloak :8091] -.-> Gateway
  Gateway --> User[user-service :8080]
  Gateway --> Device[device-service :8081]
  Gateway --> Ingestion[ingestion-service :8082]
  Gateway --> Insight[insight-service :8085]
  Ingestion --> Kafka[(Kafka)]
  Kafka --> Usage[usage-service :8083]
  Usage --> Influx[(InfluxDB)]
  Usage --> Kafka
  Kafka --> Alert[alert-service :8084]
  Alert --> Mail[(Mailpit)]
  Alert --> MySQL[(MySQL)]
  User --> MySQL
  Device --> MySQL
  Insight --> Usage
  Insight --> Ollama[(Ollama)]
  Usage --> User
  Usage --> Device
  Prometheus[Prometheus :9090] --> Gateway
  Prometheus --> User
  Grafana[Grafana :3000] --> Prometheus
```

| Service | Cổng | Vai trò |
| --- | --- | --- |
| `api-gateway` | 9000 | Cổng vào. JWT cho API nghiệp vụ. Circuit breaker chỉ cho user-service |
| `user-service` | 8080 | Người dùng, ngưỡng cảnh báo. Flyway tạo `user`, `device`, `alert` |
| `device-service` | 8081 | Thiết bị gắn với người dùng. Không tự tạo schema |
| `ingestion-service` | 8082 | Nhận số liệu và publish topic `energy-usage` |
| `usage-service` | 8083 | Ghi InfluxDB, truy vấn usage, phát topic `energy-alerts`. Có route trên gateway |
| `alert-service` | 8084 | Email cảnh báo và lưu lịch sử gửi |
| `insight-service` | 8085 | Tổng quan và mẹo tiết kiệm qua Ollama |

Hạ tầng trong `docker-compose.yaml` (file đúng tên là `.yaml`, không phải `.yml`):

| Thành phần | Cổng host | Ghi chú |
| --- | --- | --- |
| MySQL 8.4 | 3306 | Database `energy_tracker`, user `root` / `password` |
| Kafka (KRaft) | 9094 | App trên máy host dùng `localhost:9094`. Trong Docker là `kafka:9092` |
| Kafka UI | 8070 | Xem topic `energy-usage` và `energy-alerts` |
| InfluxDB 2.7 | 8087 | API map từ 8086. Org `energy-org`, bucket `usage-bucket`, retention 1 tuần |
| Mailpit | 1025 / 8025 | SMTP và hộp thư web |
| Keycloak 24.0.1 | 8091 | Admin `admin` / `admin`. Realm `etracker-security-realm` được import từ `docker/keycloak/realms/etracker-security-realm.json` |
| Keycloak MySQL | không publish | Database `keycloak`, user `keycloak` / `password` |
| Prometheus | 9090 | Scrape `/actuator/prometheus` của service chạy trên host |
| Grafana | 3000 | `admin` / `admin`. Datasource Prometheus đã provision |

Gateway proxy:

| Path | Đích | Ghi chú |
| --- | --- | --- |
| `/api/v1/user/**` | `http://localhost:8080` | Circuit breaker, fallback `/fallback/user-service` |
| `/api/v1/device/**` | `http://localhost:8081` | |
| `/api/v1/ingestion/**` | `http://localhost:8082` | |
| `/api/v1/usage/**` | `http://localhost:8083` | |
| `/api/v1/insight/**` | `http://localhost:8085` | |
| `/docs/user-service/v3/api-docs` | user-service `/v3/api-docs` | Swagger UI cổng 9000 |
| `/docs/device-service/v3/api-docs` | device-service `/v3/api-docs` | Swagger UI cổng 9000 |
| `/docs/ingestion-service/v3/api-docs` | ingestion-service `/v3/api-docs` | Swagger UI cổng 9000 |
| `/docs/usage-service/v3/api-docs` | usage-service `/v3/api-docs` | Swagger UI cổng 9000 |
| `/docs/insight-service/v3/api-docs` | insight-service `/v3/api-docs` | Swagger UI cổng 9000 |

Mọi path khác trên gateway, trừ actuator, Swagger, `/docs/**` và `/error`, cần header `Authorization: Bearer <access_token>`. Service 8080–8085 không bật OAuth, nên gọi thẳng cổng service thì không cần token.

Swagger UI: http://localhost:9000/swagger-ui/index.html (http://localhost:9000/swagger-ui.html redirect về đó). Trang liệt kê cả 5 service: User, Device, Ingestion, Usage và Insight. Khi một service downstream tắt, route `/docs/**` trả về OpenAPI rỗng qua fallback `/fallback/api-docs` thay vì 500.

([về đầu trang](#readme-top))

### Built With

[![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring](https://img.shields.io/badge/Spring_Boot-4.2-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Apache Kafka](https://img.shields.io/badge/Apache_Kafka-231F20?style=for-the-badge&logo=apachekafka&logoColor=white)](https://kafka.apache.org/)
[![MySQL](https://img.shields.io/badge/MySQL-4479A1?style=for-the-badge&logo=mysql&logoColor=white)](https://www.mysql.com/)
[![InfluxDB](https://img.shields.io/badge/InfluxDB-22ADF6?style=for-the-badge&logo=influxdb&logoColor=white)](https://www.influxdata.com/)
[![Docker](https://img.shields.io/badge/Docker-2496ED?style=for-the-badge&logo=docker&logoColor=white)](https://www.docker.com/)
[![Ollama](https://img.shields.io/badge/Ollama-qwen2.5-000000?style=for-the-badge)](https://ollama.com/)

* Java 21
* Spring Boot 4.2 (user, device, ingestion dùng 4.2.0; các service còn lại dùng 4.2.1)
* Spring Cloud Gateway MVC `2026.0.1`, Resilience4j, OAuth2 Resource Server
* Springdoc OpenAPI `3.0.2` trên gateway, user-service và device-service
* Spring AI `2.1.1` với Ollama
* Spring Data JPA, Flyway (chỉ user-service), Spring Kafka
* Micrometer Prometheus trên mọi service
* InfluxDB Java client 8.0.0
* Keycloak, Prometheus, Grafana

([về đầu trang](#readme-top))



## Getting Started

Mỗi service là một project Maven độc lập, có `mvnw`. Chạy hạ tầng bằng Docker Compose, rồi khởi động từng service trên máy host. Các service kết nối MySQL, Kafka và InfluxDB qua `localhost`.

### Prerequisites

* JDK 21
* Docker và Docker Compose
* Maven 3.9+ nếu không dùng wrapper `./mvnw`
* [Ollama](https://ollama.com/) đang chạy local, đã có model `qwen2.5:1.5b`

```sh
ollama pull qwen2.5:1.5b
ollama serve
```

`insight-service` đặt `pull-model-strategy: never`, nên model phải có sẵn trước khi service khởi động.

### Installation

1. Clone repository
   ```sh
    git clone https://github.com/yuhhz52/enrgy_tracker.git
    cd enrgy_tracker
   ```
2. Khởi động hạ tầng. Lần đầu Keycloak chờ MySQL của nó healthy rồi mới lên.
   ```sh
    docker compose up -d
   ```
3. Chạy từng service (mỗi lệnh một terminal). Chạy `user-service` trước: Flyway của service này tạo bảng `user`, `device` và `alert` mà device-service và alert-service dùng chung.
   ```sh
    cd user-service && ./mvnw spring-boot:run
    cd device-service && ./mvnw spring-boot:run
    cd ingestion-service && ./mvnw spring-boot:run
    cd usage-service && ./mvnw spring-boot:run
    cd alert-service && ./mvnw spring-boot:run
    cd insight-service && ./mvnw spring-boot:run
    cd api-gateway && ./mvnw spring-boot:run
   ```
4. Kiểm tra cổng
   | URL | Kỳ vọng |
    | --- | --- |
    | http://localhost:9000/actuator/health | Gateway UP. Cổng này public, không cần token |
    | http://localhost:9000/swagger-ui/index.html | Swagger 5 service: User, Device, Ingestion, Usage, Insight |
    | http://localhost:8070 | Kafka UI |
    | http://localhost:8087 | InfluxDB (`admin` / `password123`) |
    | http://localhost:8025 | Hộp thư Mailpit |
    | http://localhost:8091 | Keycloak (`admin` / `admin`) |
    | http://localhost:9090 | Prometheus |
    | http://localhost:3000 | Grafana (`admin` / `admin`) |

`ingestion-service` bật sẵn hai bộ mô phỏng (`simulation.continuous.enabled` và `simulation.parallel.enabled`). Chúng POST dữ liệu giả mỗi 5 giây cho `deviceId` từ 1 đến 10. Tắt trong `ingestion-service/src/main/resources/application.yaml` nếu chỉ muốn dữ liệu thật.

Thông tin kết nối mặc định nằm trong từng `application.yaml` và `docker-compose.yaml`:

| Biến | Giá trị |
| --- | --- |
| MySQL | `jdbc:mysql://localhost:3306/energy_tracker`, `root` / `password` |
| Kafka bootstrap | `localhost:9094` |
| InfluxDB | `http://localhost:8087`, org `energy-org`, bucket `usage-bucket`, token `my-super-secret-auth-token` |
| SMTP | `localhost:1025` |
| Ollama model | `qwen2.5:1.5b` |
| Keycloak issuer | `http://localhost:8091/realms/etracker-security-realm` |
| Grafana / Prometheus | http://localhost:3000 , http://localhost:9090 |

([về đầu trang](#readme-top))



## Usage

Tạo người dùng, gắn thiết bị, đẩy một điểm đo, rồi đọc usage và insight.

Các lệnh bên dưới gọi thẳng service (8080–8085) vì những cổng đó không kiểm tra JWT. Gọi cùng path qua gateway cổng 9000 thì thêm `Authorization: Bearer <access_token>` của realm `etracker-security-realm`.

Lấy token bằng client service account được import sẵn:

```sh
curl -s -X POST 'http://localhost:8091/realms/etracker-security-realm/protocol/openid-connect/token' \
  -d 'client_id=energy-tracker-client' \
  -d 'client_secret=OejqFgqK2KdUESKrVL5B4UIzL2bqsSQL' \
  -d 'grant_type=client_credentials' | python3 -c 'import sys,json;print(json.load(sys.stdin)["access_token"])'
```

Nếu Keycloak đã chạy từ trước khi thêm file realm vào repo, restart container `keycloak` (vẫn giữ DB `docker/mysql_keycloak_data`) để `--import-realm` chạy lại; với DB sạch thì realm được tạo ngay lần khởi động đầu tiên.

Payload tiêu thụ dùng `deviceId` (số), `energyConsumed` (kWh) và `timestamp`. Không dùng field `watts`.

### 1. Tạo người dùng

`alerting: true` và `energyAlertingThreshold` là điều kiện để usage-service phát cảnh báo. Ngưỡng so với tổng kWh của mọi thiết bị thuộc user trong 1 giờ gần nhất.

```sh
curl -s -X POST http://localhost:8080/api/v1/user \
  -H 'Content-Type: application/json' \
  -d '{
    "name": "An",
    "surname": "Nguyen",
    "email": "an@example.com",
    "address": "Ha Noi",
    "alerting": true,
    "energyAlertingThreshold": 5.0
  }'
```

```sh
curl -s http://localhost:8080/api/v1/user/1
curl -s -X PUT http://localhost:8080/api/v1/user/1 \
  -H 'Content-Type: application/json' \
  -d '{
    "name": "An",
    "surname": "Nguyen",
    "email": "an@example.com",
    "address": "Ha Noi",
    "alerting": true,
    "energyAlertingThreshold": 8.0
  }'
curl -s -X DELETE http://localhost:8080/api/v1/user/1
```

### 2. Tạo thiết bị

`type` nhận một trong: `SPEAKER`, `CAMERA`, `THERMOSTAT`, `LIGHT`, `LOCK`, `DOORBELL`.

```sh
curl -s -X POST http://localhost:8081/api/v1/device/create \
  -H 'Content-Type: application/json' \
  -d '{
    "name": "Den phong khach",
    "type": "LIGHT",
    "location": "Phong khach",
    "userId": 1
  }'
```

```sh
curl -s http://localhost:8081/api/v1/device/1
curl -s http://localhost:8081/api/v1/device/user/1
curl -s -X PUT http://localhost:8081/api/v1/device/update/1 \
  -H 'Content-Type: application/json' \
  -d '{
    "name": "Den phong khach",
    "type": "LIGHT",
    "location": "Phong an",
    "userId": 1
  }'
curl -s -X DELETE http://localhost:8081/api/v1/device/delete/1
```

### 3. Gửi số liệu tiêu thụ

```sh
curl -s -X POST http://localhost:8082/api/v1/ingestion \
  -H 'Content-Type: application/json' \
  -d '{
    "deviceId": 1,
    "energyConsumed": 1.25,
    "timestamp": "2026-12-26T14:00:00Z"
  }'
```

Sự kiện vào topic `energy-usage`. `usage-service` ghi measurement `energy_usage` (tag `deviceId`, field `energyConsumed`) vào bucket `usage-bucket`.

### 4. Xem điện đã dùng

`days` mặc định là 3. Endpoint này có trên usage-service, hoặc qua gateway tại `/api/v1/usage/{userId}` với Bearer token.

```sh
curl -s 'http://localhost:8083/api/v1/usage/1?days=3'
```

Response gồm `userId` và danh sách thiết bị kèm `energyConsumed` đã cộng trong khoảng ngày đó.

### 5. Xin nhận xét từ Ollama

Cả hai endpoint lấy usage 3 ngày, cộng tổng kWh, rồi gửi prompt sang model. Gateway cũng proxy các path này tới cổng 8085 khi request có Bearer token.

```sh
curl -s http://localhost:8085/api/v1/insight/saving-tips/1
curl -s http://localhost:8085/api/v1/insight/overview/1
```

Body trả về dạng:

```json
{
  "userId": 1,
  "tips": "noi dung model tra ve",
  "energyUsage": 3.75
}
```

### 6. Xem email cảnh báo

Khi tổng điện 1 giờ của user vượt ngưỡng, alert-service gửi mail. Mở http://localhost:8025. Bản ghi gửi (thành công hoặc thất bại) nằm ở bảng `alert`.

([về đầu trang](#readme-top))



## Known issues

Những điểm dưới đây là lệch giữa cấu hình và hành vi thực tế, đọc từ source hiện tại.

1. **Alert consumer thiếu trusted packages.** `usage-service` khai báo `spring.json.trusted.packages=com.yuhhz52.kafka.event`. `alert-service` chỉ có `spring.json.type.mapping` cho `AlertingEvent`, không khai báo trusted packages. Consumer alert có thể từ chối message.
2. **Schema nằm một chỗ.** Chỉ `user-service` chạy Flyway. `device-service` và `alert-service` dùng `ddl-auto: none` trên cùng database. Chưa chạy user-service thì hai service kia không có bảng.
3. **Volume MySQL gắn hai lần.** `db-data` được mount vào cả `/var/lib/mysql` và `/var/log/mysql`. Volume tên `kafka-data` được khai báo nhưng Kafka thực tế dùng bind mount `./docker/kafka_data`.
4. **Mô phỏng bật mặc định.** Ingestion tự POST dữ liệu giả mỗi 5 giây cho `deviceId` 1–10. Dữ liệu này vào Kafka kể cả khi chưa có thiết bị tương ứng trong MySQL.
5. **Chưa có `LICENSE`.**

([về đầu trang](#readme-top))



## Roadmap

- [x] CRUD người dùng và thiết bị
- [x] Ingestion qua Kafka và lưu InfluxDB
- [x] Cảnh báo ngưỡng theo giờ, gửi email qua Mailpit
- [x] Insight cục bộ với Ollama
- [x] API Gateway, circuit breaker cho user-service, route insight tới cổng 8085
- [x] Bộ mô phỏng dữ liệu liên tục
- [x] Actuator Prometheus và dashboard Grafana
- [x] OAuth2 resource server trên gateway
- [x] Commit realm Keycloak `etracker-security-realm` để gateway cấp token được
- [x] Đưa usage-service ra gateway và Swagger
- [x] Đầy đủ Swagger cho cả 5 service, fallback OpenAPI khi downstream tắt
- [ ] Trusted packages cho alert-service
- [ ] Tách schema device và alert khỏi Flyway của user-service

Xem [issues](https://github.com/yuhhz52/enrgy_tracker/issues) để theo dõi việc đang mở.

([về đầu trang](#readme-top))



## Contributing

Mọi góp ý đều có ích. Fork repo, mở pull request, hoặc tạo issue gắn nhãn `enhancement`.

1. Fork project
2. Tạo nhánh (`git checkout -b feature/TenTinhNang`)
3. Commit (`git commit -m 'Add TenTinhNang'`)
4. Push (`git push origin feature/TenTinhNang`)
5. Mở Pull Request

Giữ thay đổi trong đúng service liên quan. Cấu hình cổng, topic Kafka và URL service nằm ở `application.yaml` của service đó.

### Top contributors

[![Contributors](https://contrib.rocks/image?repo=yuhhz52/enrgy_tracker)](https://github.com/yuhhz52/enrgy_tracker/graphs/contributors)

([về đầu trang](#readme-top))



## License

Repository chưa kèm file giấy phép. Thêm `LICENSE` trước khi phân phối lại mã nguồn.

([về đầu trang](#readme-top))



## Contact

Dự án: [yuhhz52/enrgy_tracker](https://github.com/yuhhz52/enrgy_tracker)

([về đầu trang](#readme-top))



## Acknowledgments

* [Best README Template](https://github.com/othneildrew/Best-README-Template)
* [Spring Boot](https://spring.io/projects/spring-boot)
* [Spring Cloud Gateway](https://spring.io/projects/spring-cloud-gateway)
* [Spring AI](https://spring.io/projects/spring-ai)
* [Apache Kafka](https://kafka.apache.org/)
* [InfluxDB](https://www.influxdata.com/)
* [Ollama](https://ollama.com/)
* [Mailpit](https://mailpit.axllent.org/)
* [Keycloak](https://www.keycloak.org/)
* [Prometheus](https://prometheus.io/)
* [Grafana](https://grafana.com/)
* [Shields.io](https://shields.io)

([về đầu trang](#readme-top))
