# 👕 Expose Printing - Jersey E-Commerce System

![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.4.1-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white)
![Java](https://img.shields.io/badge/Java-17-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4479A1?style=for-the-badge&logo=postgresql&logoColor=white)
![Thymeleaf](https://img.shields.io/badge/Thymeleaf-005F0F?style=for-the-badge&logo=thymeleaf&logoColor=white)
![Bootstrap](https://img.shields.io/badge/Bootstrap-5.3-7952B3?style=for-the-badge&logo=bootstrap&logoColor=white)

**Expose Printing** is a professional-grade full-stack e-commerce platform dedicated to jersey customization and retail. Built with Spring Boot and PostgreSQL, it provides a robust system for managing products, customers, and orders with integrated payment and cloud storage solutions.

---

## 📖 Development Journey

### The Challenge: Semester 4 Academic Project

This platform originated as a comprehensive academic project during Semester 4 of my Information Systems Engineering degree. What started as a team assignment evolved into a technical showcase that challenged conventional expectations and demonstrated the power of early planning and dedicated execution.

### Multi-Subject Integration

The project was uniquely designed to fulfill requirements across four critical subjects simultaneously:

- **CSC584 (Enterprise Programming)**: Backend architecture and business logic implementation
- **ICT502 (Database Engineering)**: Database design, optimization, and CRUD operations
- **ICT551 (Human Computer Interaction)**: Frontend design principles and user experience
- **ISP551 (System Design & Implementation)**: Complete system architecture and SDLC practices

### Team Composition & Role Distribution

While officially a four-member team project, the technical implementation was undertaken entirely by a single developer, showcasing end-to-end full-stack capabilities:

- **Muhammad Ilyas Bin Amran**: Solo Developer (Frontend, Backend, Database), System Analyst, System Designer
- **Khairul Amirin Bin Ahmad Shafri**: Lead Technical Writer, System Analyst, System Designer
- **Izzul Syahmi & Mashitah Balqis**: Documentation Support

### Development Timeline

#### Phase 1: Early Start (February - March, Semester Break)
Began development during the semester 3 break, establishing the foundation:
- Complete authentication system (login, registration, password management)
- Customer and admin portal interfaces
- Profile management functionality

#### Phase 2: Core Development (March - June, 4 Months)
Systematic implementation following the Software Development Life Cycle:
- Full-featured e-commerce functionality
- Administrative dashboard with analytics
- Order processing and inventory management
- Payment gateway integration

**Original Implementation**: [Java Servlets + JSP + JDBC + Oracle](https://github.com/unatesta175/Clothing-Store-Ecommerce-with-Java-Servlets-JSP-JDBC)

#### Phase 3: Framework Modernization (June - July, 1 Month)
To demonstrate adaptability and modern development practices, the entire system was reconstructed using contemporary frameworks:
- Migrated from Jakarta EE to **Spring Boot**
- Database transition from Oracle to **PostgreSQL**
- Leveraged Spring Data JPA and Hibernate for rapid schema generation
- Achieved deployment-ready status in just 30 days

**Modernized Version**: [Spring Boot + PostgreSQL + JPA](https://github.com/unatesta175/Clothing-Store-Ecommerce-System-with-Java-Spring-Boot-)

#### Phase 4: Microservices Architecture (July)
Extended the project with a dedicated registration microservice at the instructor's request, demonstrating understanding of distributed systems architecture.

**Microservice Implementation**: [Customer Registration Microservice](https://github.com/unatesta175/Register-Microservice-For-Clothing-Store-Ecommerce-System-with-Java-Spring-Boot-)

### Achievement Highlights

- **Deployment Success**: Out of 96 students across 3 groups, only 2 groups successfully deployed both main application and microservices to production hosting services
- **Early Completion**: Finished by Week 12, allowing focused preparation for final assessments
- **Academic Excellence**: Achieved Dean's List with GPA 3.78 (6 A grades, 1 A-, 1 B-)
- **Multiple Implementations**: Delivered 3 distinct codebases (Jakarta EE, Spring Boot, Microservice) within 6 months

### Key Takeaway

This project challenged the prevailing narrative that Semester 4 would be the most difficult term. Through early preparation, disciplined execution, and comprehensive understanding of the full development stack, it became a demonstration that ambitious technical goals are achievable even under academic pressure. The experience reinforced that starting early and maintaining consistent progress transforms seemingly impossible challenges into manageable milestones.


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
