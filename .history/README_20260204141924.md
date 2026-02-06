# 👕 Expose Printing - Jersey E-Commerce System

![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.4.1-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white)
![Java](https://img.shields.io/badge/Java-17-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4479A1?style=for-the-badge&logo=postgresql&logoColor=white)
![Thymeleaf](https://img.shields.io/badge/Thymeleaf-005F0F?style=for-the-badge&logo=thymeleaf&logoColor=white)
![Bootstrap](https://img.shields.io/badge/Bootstrap-5.3-7952B3?style=for-the-badge&logo=bootstrap&logoColor=white)

**Expose Printing** is a professional-grade full-stack e-commerce platform dedicated to jersey customization and retail. Built with Spring Boot and PostgreSQL, it provides a robust system for managing products, customers, and orders with integrated payment and cloud storage solutions.

---

## 🏗️ System Architecture

```
┌─────────────────────────────────────────────────────────────────────────────────────────┐
│                                      CLIENTS                                            │
│                                                                                         │
│    ┌──────────────┐     ┌──────────────┐     ┌──────────────┐     ┌──────────────┐     │
│    │   Browser    │     │   Browser    │     │   Browser    │     │   Mobile     │     │
│    │  (Customer)  │     │   (Admin)    │     │   (Staff)    │     │   Browser    │     │
│    └──────┬───────┘     └──────┬───────┘     └──────┬───────┘     └──────┬───────┘     │
│           │                    │                    │                    │              │
└───────────┼────────────────────┼────────────────────┼────────────────────┼──────────────┘
            │                    │                    │                    │
            └────────────────────┴────────────────────┴────────────────────┘
                                          │
                                          │ HTTPS
                                          ▼
┌─────────────────────────────────────────────────────────────────────────────────────────┐
│                              HEROKU CLOUD PLATFORM                                      │
│  ┌───────────────────────────────────────────────────────────────────────────────────┐  │
│  │                        EXPOSE PRINTING - MAIN APPLICATION                         │  │
│  │                            (Spring Boot 3.4.1 / Java 17)                          │  │
│  │                                                                                   │  │
│  │  ┌─────────────────────────────────────────────────────────────────────────────┐  │  │
│  │  │                           PRESENTATION LAYER                                │  │  │
│  │  │  ┌─────────────┐ ┌─────────────┐ ┌─────────────┐ ┌─────────────────────┐   │  │  │
│  │  │  │  Thymeleaf  │ │ Bootstrap 5 │ │ JavaScript  │ │ UI Libraries        │   │  │  │
│  │  │  │  Templates  │ │     CSS     │ │   (AJAX)    │ │ (ECharts, Swiper..) │   │  │  │
│  │  │  └─────────────┘ └─────────────┘ └─────────────┘ └─────────────────────┘   │  │  │
│  │  └─────────────────────────────────────────────────────────────────────────────┘  │  │
│  │                                        │                                          │  │
│  │  ┌─────────────────────────────────────────────────────────────────────────────┐  │  │
│  │  │                           CONTROLLER LAYER                                  │  │  │
│  │  │  ┌────────────────┐ ┌────────────────┐ ┌────────────────┐ ┌──────────────┐  │  │  │
│  │  │  │ CustomerController│ ProductController│ OrderController │ CartController│  │  │  │
│  │  │  └────────────────┘ └────────────────┘ └────────────────┘ └──────────────┘  │  │  │
│  │  │  ┌────────────────┐ ┌────────────────┐ ┌────────────────┐ ┌──────────────┐  │  │  │
│  │  │  │ PaymentController│ EmployeeController│DashboardController│MicroserviceCtrl│ │  │  │
│  │  │  └────────────────┘ └────────────────┘ └────────────────┘ └──────┬───────┘  │  │  │
│  │  └──────────────────────────────────────────────────────────────────┼──────────┘  │  │
│  │                                        │                            │             │  │
│  │  ┌─────────────────────────────────────────────────────────────────────────────┐  │  │
│  │  │                         BUSINESS LOGIC LAYER                                │  │  │
│  │  │  ┌─────────────┐ ┌─────────────┐ ┌─────────────┐ ┌─────────────────────┐   │  │  │
│  │  │  │   Models    │ │    DTOs     │ │   Config    │ │   RestTemplate      │   │  │  │
│  │  │  │ (Entities)  │ │             │ │  (Security) │ │   (HTTP Client)     │───┼───┼───┐
│  │  │  └─────────────┘ └─────────────┘ └─────────────┘ └─────────────────────┘   │  │  │ │
│  │  └─────────────────────────────────────────────────────────────────────────────┘  │  │ │
│  │                                        │                                          │  │ │
│  │  ┌─────────────────────────────────────────────────────────────────────────────┐  │  │ │
│  │  │                          DATA ACCESS LAYER                                  │  │  │ │
│  │  │  ┌────────────────┐ ┌────────────────┐ ┌────────────────┐ ┌──────────────┐  │  │  │ │
│  │  │  │CustomerRepository│ ProductRepository│  OrderRepository │ CartRepository│  │  │  │ │
│  │  │  └────────────────┘ └────────────────┘ └────────────────┘ └──────────────┘  │  │  │ │
│  │  │  ┌────────────────┐ ┌────────────────┐ ┌────────────────┐                   │  │  │ │
│  │  │  │PaymentRepository│ EmployeeRepository│OrderItemRepository│ Spring Data JPA │  │  │ │
│  │  │  └────────────────┘ └────────────────┘ └────────────────┘                   │  │  │ │
│  │  └──────────────────────────────────────────────────────────────────────────────┘  │  │ │
│  │                                        │                                          │  │ │
│  └────────────────────────────────────────┼──────────────────────────────────────────┘  │ │
│                                           │                                             │ │
└───────────────────────────────────────────┼─────────────────────────────────────────────┘ │
                                            │                                               │
                    ┌───────────────────────┼───────────────────────┐                       │
                    │                       │                       │                       │
                    ▼                       ▼                       ▼                       │
┌───────────────────────────┐  ┌─────────────────────┐  ┌─────────────────────┐            │
│     TOYYIBPAY API         │  │     IMGBB API       │  │   AWS RDS           │            │
│  ┌─────────────────────┐  │  │  ┌───────────────┐  │  │  ┌───────────────┐  │            │
│  │  Payment Gateway    │  │  │  │ Image Upload  │  │  │  │  PostgreSQL   │  │            │
│  │  - Bill Creation    │  │  │  │ - Product Pics│  │  │  │   Database    │  │            │
│  │  - Transaction      │  │  │  │ - Cloud CDN   │  │  │  │               │  │            │
│  │  - Callback/Webhook │  │  │  └───────────────┘  │  │  │  - Customers  │  │            │
│  └─────────────────────┘  │  └─────────────────────┘  │  │  - Products   │  │            │
└───────────────────────────┘                           │  │  - Orders     │  │            │
                                                        │  │  - Payments   │  │            │
                                                        │  │  - Employees  │  │            │
                                                        │  │  - Cart       │  │            │
                                                        │  └───────────────┘  │            │
                                                        └──────────┬──────────┘            │
                                                                   │                       │
                                                                   │ JDBC                  │
            ┌──────────────────────────────────────────────────────┘                       │
            │                                                                              │
            │         HTTP REST API                                                        │
            │         POST /api/register/auth                                              │
            ▼                                                                              │
┌─────────────────────────────────────────────────────────────────────────────────────────┐│
│                              RENDER CLOUD PLATFORM                                      ││
│  ┌───────────────────────────────────────────────────────────────────────────────────┐  ││
│  │                    REGISTER SERVICE - MICROSERVICE                                │  ││
│  │                       (Spring Boot 3.2.0 / Java 17)                               │  ││
│  │                                                                                   │  ││
│  │  ┌─────────────────┐  ┌─────────────────┐  ┌─────────────────┐                   │  ││
│  │  │ Registration    │  │  Registration   │  │   Customer      │                   │  ││
│  │  │  Controller     │──│    Service      │──│   Repository    │───────────────────┼──┼┘
│  │  │                 │  │                 │  │                 │                   │  │
│  │  │ POST /api/      │  │ - Validate      │  │ - Save Customer │                   │  │
│  │  │   register/auth │  │ - Check Email   │  │ - Check Exists  │                   │  │
│  │  │ GET /api/       │  │ - Create User   │  │                 │                   │  │
│  │  │   register/     │  │                 │  │                 │                   │  │
│  │  │   health        │  │                 │  │                 │                   │  │
│  │  └─────────────────┘  └─────────────────┘  └─────────────────┘                   │  │
│  │                                                                                   │  │
│  │  URL: https://register-service-o58v.onrender.com                                 │  │
│  └───────────────────────────────────────────────────────────────────────────────────┘  │
│                                                                                         │
└─────────────────────────────────────────────────────────────────────────────────────────┘
```

### Architecture Overview

| Component | Platform | Technology | Purpose |
|-----------|----------|------------|---------|
| **Main Application** | Heroku | Spring Boot 3.4.1 | E-commerce platform, UI, business logic |
| **Register Service** | Render | Spring Boot 3.2.0 | Customer registration microservice |
| **Database** | AWS RDS | PostgreSQL | Shared data storage |
| **Payment API** | ToyyibPay | REST API | Payment processing |
| **Image Storage** | ImgBB | REST API | Product image hosting |

### Communication Flow

```
┌──────────────┐    1. User fills form     ┌──────────────────┐
│   Browser    │ ─────────────────────────▶│   Main App       │
│              │                           │   (Heroku)       │
└──────────────┘                           └────────┬─────────┘
                                                    │
                                           2. POST /api/register/auth
                                                    │
                                                    ▼
                                           ┌──────────────────┐
                                           │ Register Service │
                                           │    (Render)      │
                                           └────────┬─────────┘
                                                    │
                                           3. Save to Database
                                                    │
                                                    ▼
                                           ┌──────────────────┐
                                           │   PostgreSQL     │
                                           │   (AWS RDS)      │
                                           └──────────────────┘
```

---

## 🚀 Key Features

### 👤 Customer Experience
*   **Secure Authentication**: Role-based login and registration system using Bcrypt encryption.
*   **Product Discovery**: Browse jerseys by category (Topwear/Bottomwear) with AJAX-powered interactions.
*   **Seamless Shopping**: Integrated shopping cart and checkout workflow.
*   **Payment Integration**: Secure transactions via **ToyyibPay** payment gateway.
*   **Order Tracking**: Real-time order status updates and historical tracking for customers.

### 🛠️ Admin & Staff Management
*   **Business Dashboard**: Visualized analytics for sales performance and inventory status.
*   **Inventory Control**: Full CRUD management for products with **ImgBB API** for cloud image hosting.
*   **Fulfillment Workflow**: Centralized order management to process and update shipping statuses.
*   **Employee Records**: Management system for staff roles and access permissions.

---

## 🛠️ Tech Stack & Dependencies

### Backend (Java/Spring Boot)
*   **Java 17 & Spring Boot 3.4.1**: Core application framework.
*   **Spring Security**: Used for crypto-based password hashing (Bcrypt).
*   **Spring Data JPA (Hibernate)**: ORM for database management.
*   **PostgreSQL**: Primary relational database (hosted on AWS RDS).
*   **Spring Boot Validation**: For robust server-side data validation.
*   **Lombok**: To reduce boilerplate code (Getters, Setters, etc.).
*   **JScience**: For advanced scientific and engineering calculations.
*   **Spring Boot DevTools**: For an optimized development experience.

### Frontend
*   **Thymeleaf**: Server-side template engine.
*   **Bootstrap 5**: Responsive UI framework.
*   **JavaScript (AJAX)**: For dynamic, asynchronous page updates.
*   **Extensive UI Libraries**: Includes FontAwesome, ECharts, FullCalendar, Leaflet, Swiper, TinyMCE, Lodash, and more for a rich user experience.

### External APIs & Services
*   **ToyyibPay API**: Secure online payment processing.
*   **ImgBB API**: Automated cloud storage for product images.
*   **Maven**: Dependency management and build automation.

---

## 📂 Project Structure

```text
src/main/java/com/heroku/java/
├── config/             # Security, JPA, and Web Configurations
├── controller/         # REST and Web Controllers
├── model/              # JPA Entities & Domain Logic
├── repository/         # Data Access Layer
└── dto/                # Data Transfer Objects
```

---

## 🔧 Setup & Installation

1.  **Clone the Repository**:
    ```bash
    git clone https://github.com/unatesta175/polar-basin-05164.git
    cd polar-basin-05164
    ```

2.  **Database Setup**:
    *   Configure your PostgreSQL instance.
    *   Update `src/main/resources/application.properties` with your credentials.

3.  **Launch the Application**:
    ```bash
    ./mvnw spring-boot:run
    ```

4.  **Access the Platform**:
    Open [http://localhost:5001](http://localhost:5001) in your browser.

---

## 👨‍💻 Developed By

**Muhammad Ilyas Bin Amran**  
*Full-Stack Developer | Information Systems Engineering Student*

📧 **Email**: [muhammadilyasamran@gmail.com](mailto:muhammadilyasamran@gmail.com)  
🐙 **GitHub**: [@unatesta175](https://github.com/unatesta175)  
🔗 **LinkedIn**: [muhammad-ilyas-bin-amran-3a9a2a298](https://www.linkedin.com/in/muhammad-ilyas-bin-amran-3a9a2a298)

---

## 📜 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.
