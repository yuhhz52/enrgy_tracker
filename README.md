<a id="readme-top"></a>

[![Contributors][contributors-shield]][contributors-url]
[![Forks][forks-shield]][forks-url]
[![Stargazers][stars-shield]][stars-url]
[![Issues][issues-shield]][issues-url]
[![Java][java-shield]][java-url]
[![Spring Boot][spring-shield]][spring-url]

<!-- PROJECT LOGO -->
<br />
<div align="center">
  <h1>⚡ Energy Tracker</h1>

  <p align="center">
    Hệ thống theo dõi điện năng tiêu thụ, cảnh báo vượt ngưỡng và gợi ý tiết kiệm điện bằng AI chạy cục bộ.
    <br />
    Xây dựng theo kiến trúc Spring Boot microservices.
    <br />
    <a href="https://github.com/yuhhz52/enrgy_tracker/issues/new?labels=bug">Báo lỗi</a>
    ·
    <a href="https://github.com/yuhhz52/enrgy_tracker/issues/new?labels=enhancement">Đề xuất tính năng</a>
  </p>
</div>

<!-- TABLE OF CONTENTS -->
<details>
  <summary>Mục lục</summary>
  <ol>
    <li><a href="#about-the-project">About The Project</a>
      <ul>
        <li><a href="#kiến-trúc">Kiến trúc</a></li>
        <li><a href="#built-with">Built With</a></li>
      </ul>
    </li>
    <li><a href="#getting-started">Getting Started</a>
      <ul>
        <li><a href="#prerequisites">Prerequisites</a></li>
        <li><a href="#installation">Installation</a></li>
      </ul>
    </li>
    <li><a href="#usage">Usage</a></li>
    <li><a href="#roadmap">Roadmap</a></li>
    <li><a href="#contributing">Contributing</a></li>
    <li><a href="#license">License</a></li>
    <li><a href="#contact">Contact</a></li>
    <li><a href="#acknowledgments">Acknowledgments</a></li>
  </ol>
</details>

<!-- ABOUT THE PROJECT -->
## About The Project

Energy Tracker thu thập số liệu điện của thiết bị, lưu chuỗi thời gian, tổng hợp mức tiêu thụ theo người dùng, gửi email khi vượt ngưỡng và dùng mô hình ngôn ngữ cục bộ để viết nhận xét cùng mẹo tiết kiệm điện.

Luồng dữ liệu:

1. **Ingestion** nhận bản ghi tiêu thụ (hoặc bộ mô phỏng nội bộ) và đẩy sự kiện lên Kafka topic `energy-usage`.
2. **Usage** đọc topic đó, ghi điểm đo vào InfluxDB, rồi mỗi 10 giây cộng điện của 1 giờ gần nhất theo từng người dùng.
3. Nếu tổng vượt `energyAlertingThreshold` và người dùng bật `alerting`, Usage phát sự kiện lên topic `energy-alerts`.
4. **Alert** nhận sự kiện, gửi email qua Mailpit và lưu trạng thái gửi vào bảng `alert`.
5. **Insight** lấy tổng điện 3 ngày gần nhất từ Usage và hỏi Ollama (`qwen2.5:1.5b`) để trả về tổng quan hoặc 3 mẹo tiết kiệm.

<p align="right">(<a href="#readme-top">về đầu trang</a>)</p>

### Kiến trúc

```mermaid
flowchart LR
  Client[Client / Simulator] --> Gateway[API Gateway :9000]
  Gateway --> User[user-service :8080]
  Gateway --> Device[device-service :8081]
  Gateway --> Ingestion[ingestion-service :8082]
  Ingestion --> Kafka[(Kafka)]
  Kafka --> Usage[usage-service :8083]
  Usage --> Influx[(InfluxDB)]
  Usage --> Kafka
  Kafka --> Alert[alert-service :8084]
  Alert --> Mail[(Mailpit)]
  Alert --> MySQL[(MySQL)]
  User --> MySQL
  Device --> MySQL
  Insight[insight-service :8085] --> Usage
  Insight --> Ollama[(Ollama)]
  Usage --> User
  Usage --> Device
```

| Service | Cổng | Vai trò |
| --- | --- | --- |
| `api-gateway` | 9000 | Cổng vào, circuit breaker cho user-service |
| `user-service` | 8080 | Người dùng, ngưỡng cảnh báo, Flyway |
| `device-service` | 8081 | Thiết bị gắn với người dùng |
| `ingestion-service` | 8082 | Nhận số liệu và publish `energy-usage` |
| `usage-service` | 8083 | Ghi InfluxDB, truy vấn usage, phát cảnh báo |
| `alert-service` | 8084 | Email cảnh báo và lưu lịch sử gửi |
| `insight-service` | 8085 | Tổng quan và mẹo tiết kiệm qua Ollama |

Hạ tầng trong `docker-compose.yaml`:

| Thành phần | Cổng host | Ghi chú |
| --- | --- | --- |
| MySQL | 3306 | Database `energy_tracker`, user `root` / `password` |
| Kafka (KRaft) | 9094 | Client trên máy host dùng `localhost:9094`; trong Docker là `kafka:9092` |
| Kafka UI | 8070 | Giao diện topic |
| InfluxDB 2.7 | 8087 | Org `energy-org`, bucket `usage-bucket`, retention 1 tuần |
| Mailpit | 1025 / 8025 | SMTP và giao diện email |

Gateway hiện proxy các path sau:

| Path | Đích |
| --- | --- |
| `/api/v1/user/**` | `http://localhost:8080` |
| `/api/v1/device/**` | `http://localhost:8081` |
| `/api/v1/ingestion/**` | `http://localhost:8082` |
| `/api/v1/insight/**` | `http://localhost:8083` |

`usage-service` không đi qua gateway. Insight đang lắng nghe **8085**, trong khi route gateway của insight trỏ tới **8083** (cổng của usage-service). Gọi insight trực tiếp ở cổng 8085 cho đến khi route được chỉnh lại.

<p align="right">(<a href="#readme-top">về đầu trang</a>)</p>

### Built With

[![Java][java-shield]][java-url]
[![Spring][spring-shield]][spring-url]
[![Apache Kafka][kafka-shield]][kafka-url]
[![MySQL][mysql-shield]][mysql-url]
[![InfluxDB][influx-shield]][influx-url]
[![Docker][docker-shield]][docker-url]
[![Ollama][ollama-shield]][ollama-url]

* Java 21
* Spring Boot 4.2 (user, device, ingestion dùng 4.2.0; các service còn lại dùng 4.2.1)
* Spring Cloud Gateway MVC `2026.0.1` và Resilience4j
* Spring AI `2.1.1` với Ollama
* Spring Data JPA, Flyway, Spring Kafka
* InfluxDB Java client 8.0.0

<p align="right">(<a href="#readme-top">về đầu trang</a>)</p>

<!-- GETTING STARTED -->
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

2. Khởi động MySQL, Kafka, Kafka UI, InfluxDB và Mailpit

   ```sh
   docker compose up -d
   ```

3. Chạy từng service (mỗi lệnh một terminal). Flyway của `user-service` tạo bảng `user`, `device` và `alert`.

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
   | http://localhost:9000/actuator/health | Gateway UP |
   | http://localhost:8070 | Kafka UI |
   | http://localhost:8087 | InfluxDB (`admin` / `password123`) |
   | http://localhost:8025 | Hộp thư Mailpit |

`ingestion-service` bật sẵn hai bộ mô phỏng (`simulation.continuous.enabled` và `simulation.parallel.enabled`). Chúng POST dữ liệu giả mỗi 5 giây cho `deviceId` từ 1 đến 10. Tắt trong `ingestion-service/src/main/resources/application.yaml` nếu chỉ muốn dữ liệu thật.

Thông tin kết nối mặc định nằm trong từng `application.yaml` và `docker-compose.yaml`:

| Biến | Giá trị |
| --- | --- |
| MySQL | `jdbc:mysql://localhost:3306/energy_tracker`, `root` / `password` |
| Kafka bootstrap | `localhost:9094` |
| InfluxDB | `http://localhost:8087`, org `energy-org`, bucket `usage-bucket`, token `my-super-secret-auth-token` |
| SMTP | `localhost:1025` |
| Ollama model | `qwen2.5:1.5b` |

<p align="right">(<a href="#readme-top">về đầu trang</a>)</p>

<!-- USAGE EXAMPLES -->
## Usage

Tạo người dùng, gắn thiết bị, đẩy một điểm đo, rồi đọc usage và insight. Các lệnh user, device và ingestion đi qua gateway cổng 9000. Usage và insight gọi thẳng service.

### 1. Tạo người dùng

`alerting: true` và `energyAlertingThreshold` là điều kiện để usage-service phát cảnh báo. Ngưỡng so với tổng kWh của mọi thiết bị thuộc user trong 1 giờ gần nhất.

```sh
curl -s -X POST http://localhost:9000/api/v1/user \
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
curl -s http://localhost:9000/api/v1/user/1
curl -s -X PUT http://localhost:9000/api/v1/user/1 \
  -H 'Content-Type: application/json' \
  -d '{
    "name": "An",
    "surname": "Nguyen",
    "email": "an@example.com",
    "address": "Ha Noi",
    "alerting": true,
    "energyAlertingThreshold": 8.0
  }'
curl -s -X DELETE http://localhost:9000/api/v1/user/1
```

### 2. Tạo thiết bị

`type` nhận một trong: `SPEAKER`, `CAMERA`, `THERMOSTAT`, `LIGHT`, `LOCK`, `DOORBELL`.

```sh
curl -s -X POST http://localhost:9000/api/v1/device/create \
  -H 'Content-Type: application/json' \
  -d '{
    "name": "Den phong khach",
    "type": "LIGHT",
    "location": "Phong khach",
    "userId": 1
  }'
```

```sh
curl -s http://localhost:9000/api/v1/device/1
curl -s http://localhost:9000/api/v1/device/user/1
curl -s -X PUT http://localhost:9000/api/v1/device/update/1 \
  -H 'Content-Type: application/json' \
  -d '{
    "name": "Den phong khach",
    "type": "LIGHT",
    "location": "Phong an",
    "userId": 1
  }'
curl -s -X DELETE http://localhost:9000/api/v1/device/delete/1
```

### 3. Gửi số liệu tiêu thụ

```sh
curl -s -X POST http://localhost:9000/api/v1/ingestion \
  -H 'Content-Type: application/json' \
  -d '{
    "deviceId": 1,
    "energyConsumed": 1.25,
    "timestamp": "2026-12-26T14:00:00Z"
  }'
```

Sự kiện vào topic `energy-usage`. `usage-service` ghi measurement `energy_usage` (tag `deviceId`, field `energyConsumed`) vào bucket `usage-bucket`.

### 4. Xem điện đã dùng

`days` mặc định là 3. Endpoint này chỉ có trên usage-service.

```sh
curl -s 'http://localhost:8083/api/v1/usage/1?days=3'
```

Response gồm `userId` và danh sách thiết bị kèm `energyConsumed` đã cộng trong khoảng ngày đó.

### 5. Xin nhận xét từ Ollama

Gọi thẳng insight-service. Cả hai endpoint đều lấy usage 3 ngày, cộng tổng kWh, rồi gửi prompt sang model.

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

<p align="right">(<a href="#readme-top">về đầu trang</a>)</p>

<!-- ROADMAP -->
## Roadmap

- [x] CRUD người dùng và thiết bị
- [x] Ingestion qua Kafka và lưu InfluxDB
- [x] Cảnh báo ngưỡng theo giờ, gửi email qua Mailpit
- [x] Insight cục bộ với Ollama
- [x] API Gateway và circuit breaker cho user-service
- [x] Bộ mô phỏng dữ liệu liên tục
- [ ] Sửa route gateway của insight trỏ đúng cổng 8085
- [ ] Đưa usage-service ra gateway
- [ ] Xác thực API
- [ ] Dashboard cho chuỗi thời gian và cảnh báo

Xem [issues](https://github.com/yuhhz52/enrgy_tracker/issues) để theo dõi việc đang mở.

<p align="right">(<a href="#readme-top">về đầu trang</a>)</p>

<!-- CONTRIBUTING -->
## Contributing

Mọi góp ý đều có ích. Fork repo, mở pull request, hoặc tạo issue gắn nhãn `enhancement`.

1. Fork project
2. Tạo nhánh (`git checkout -b feature/TenTinhNang`)
3. Commit (`git commit -m 'Add TenTinhNang'`)
4. Push (`git push origin feature/TenTinhNang`)
5. Mở Pull Request

Giữ thay đổi trong đúng service liên quan. Cấu hình cổng, topic Kafka và URL service nằm ở `application.yaml` của service đó.

### Top contributors

<a href="https://github.com/yuhhz52/enrgy_tracker/graphs/contributors">
  <img src="https://contrib.rocks/image?repo=yuhhz52/enrgy_tracker" alt="Contributors" />
</a>

<p align="right">(<a href="#readme-top">về đầu trang</a>)</p>

<!-- LICENSE -->
## License

Repository chưa kèm file giấy phép. Thêm `LICENSE` trước khi phân phối lại mã nguồn.

<p align="right">(<a href="#readme-top">về đầu trang</a>)</p>

<!-- CONTACT -->
## Contact

Dự án: [yuhhz52/enrgy_tracker](https://github.com/yuhhz52/enrgy_tracker)

<p align="right">(<a href="#readme-top">về đầu trang</a>)</p>

<!-- ACKNOWLEDGMENTS -->
## Acknowledgments

* [Best README Template](https://github.com/othneildrew/Best-README-Template)
* [Spring Boot](https://spring.io/projects/spring-boot)
* [Spring Cloud Gateway](https://spring.io/projects/spring-cloud-gateway)
* [Spring AI](https://spring.io/projects/spring-ai)
* [Apache Kafka](https://kafka.apache.org/)
* [InfluxDB](https://www.influxdata.com/)
* [Ollama](https://ollama.com/)
* [Mailpit](https://mailpit.axllent.org/)
* [Shields.io](https://shields.io)

<p align="right">(<a href="#readme-top">về đầu trang</a>)</p>

<!-- MARKDOWN LINKS & IMAGES -->
[contributors-shield]: https://img.shields.io/github/contributors/yuhhz52/enrgy_tracker.svg?style=for-the-badge
[contributors-url]: https://github.com/yuhhz52/enrgy_tracker/graphs/contributors
[forks-shield]: https://img.shields.io/github/forks/yuhhz52/enrgy_tracker.svg?style=for-the-badge
[forks-url]: https://github.com/yuhhz52/enrgy_tracker/network/members
[stars-shield]: https://img.shields.io/github/stars/yuhhz52/enrgy_tracker.svg?style=for-the-badge
[stars-url]: https://github.com/yuhhz52/enrgy_tracker/stargazers
[issues-shield]: https://img.shields.io/github/issues/yuhhz52/enrgy_tracker.svg?style=for-the-badge
[issues-url]: https://github.com/yuhhz52/enrgy_tracker/issues
[java-shield]: https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white
[java-url]: https://openjdk.org/
[spring-shield]: https://img.shields.io/badge/Spring_Boot-4.2-6DB33F?style=for-the-badge&logo=springboot&logoColor=white
[spring-url]: https://spring.io/projects/spring-boot
[kafka-shield]: https://img.shields.io/badge/Apache_Kafka-231F20?style=for-the-badge&logo=apachekafka&logoColor=white
[kafka-url]: https://kafka.apache.org/
[mysql-shield]: https://img.shields.io/badge/MySQL-4479A1?style=for-the-badge&logo=mysql&logoColor=white
[mysql-url]: https://www.mysql.com/
[influx-shield]: https://img.shields.io/badge/InfluxDB-22ADF6?style=for-the-badge&logo=influxdb&logoColor=white
[influx-url]: https://www.influxdata.com/
[docker-shield]: https://img.shields.io/badge/Docker-2496ED?style=for-the-badge&logo=docker&logoColor=white
[docker-url]: https://www.docker.com/
[ollama-shield]: https://img.shields.io/badge/Ollama-qwen2.5-000000?style=for-the-badge
[ollama-url]: https://ollama.com/
