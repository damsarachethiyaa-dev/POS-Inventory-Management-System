<div align="center">

  # POS & Inventory Management System

  ### Desktop App — Java Swing

  **Fast checkout. Honest stock. Clear reports.**  
  *Role-based sales, products, customers and JasperReports invoices on a local MySQL database.*

  <br />

  <p>
    <a href="https://github.com/damsarachethiyaa-dev/POS-Inventory-Management-System/releases/latest/download/POS-Windows.zip"><img src="https://img.shields.io/badge/DOWNLOAD-WINDOWS_ZIP_(V2.0.0)-00e676?style=for-the-badge&labelColor=23272e&logo=windows&logoColor=white" alt="DOWNLOAD WINDOWS ZIP (V2.0.0)" /></a>
    &nbsp;
    <a href="https://damsarachethiyaa-dev.github.io/github-portfolio/#inventory"><img src="https://img.shields.io/badge/PORTFOLIO-CASE_STUDY-7c4dff?style=for-the-badge&labelColor=23272e&logo=googlechrome&logoColor=white" alt="PORTFOLIO CASE STUDY" /></a>
  </p>

  <p>
    <img src="https://img.shields.io/badge/JAVA-17_LTS-ED8B00?style=for-the-badge&labelColor=23272e&logo=openjdk&logoColor=white" alt="JAVA 17 LTS" />
    &nbsp;
    <img src="https://img.shields.io/badge/GUI-SWING_+_FLATLAF-5382a1?style=for-the-badge&labelColor=23272e" alt="GUI SWING + FLATLAF" />
    &nbsp;
    <img src="https://img.shields.io/badge/DATABASE-MYSQL_8.0-005C84?style=for-the-badge&labelColor=23272e&logo=mysql&logoColor=white" alt="DATABASE MYSQL 8.0" />
    &nbsp;
    <img src="https://img.shields.io/badge/REPORTS-JASPERREPORTS_6.21-2e7d32?style=for-the-badge&labelColor=23272e" alt="REPORTS JASPERREPORTS 6.21" />
    &nbsp;
    <a href="LICENSE"><img src="https://img.shields.io/badge/LICENSE-MIT-ff6d00?style=for-the-badge&labelColor=23272e" alt="LICENSE MIT" /></a>
  </p>

  <p>
    <img src="docs/readme-stats.svg" width="606" alt="Downloads, latest release v2.0.0, MIT open source" />
  </p>


</div>

<br />

---

<p align="center"><img src="docs/screenshots/sell.png" alt="The till: products on the left, payment and number pad on the right" /></p>

## Run it

You need Windows and a MySQL 8 server. Java is included.

1. Download [POS-Windows.zip](https://github.com/damsarachethiyaa-dev/POS-Inventory-Management-System/releases/latest/download/POS-Windows.zip) and extract it.
2. Open `POS.exe` and enter your MySQL user name and password. The app makes its own database.
3. Create your admin account, or tick **fill it with a sample shop** to look around first.

The sample shop's admin is `admin@pos.com` with the password `admin123`. Change it before real use.

**Coming from version 1?** Enter the same database name. Your products, customers, staff and bills are kept.

## What it does

- **Sell:** search by name or type a product number, change quantities, take cash or card. Cash shows the change to give.
- **Correct stock:** a sale, its items and the stock change are saved together or not at all. Stock can't go below zero, even with several tills selling at once.
- **Bills:** print an 80 mm receipt or open it as a PDF, now or months later. Admins can cancel a bill, which puts the stock back.
- **Products:** prices, categories, restocking, and a low stock level for each product.
- **Dashboard:** today's sales, the last 14 days, best sellers and what is running low.
- **Two roles:** admins do everything. Cashiers sell, reprint bills and look after customers.
- **Reports:** customer and staff lists as PDF, made with JasperReports.

| Orders | Products |
| :---: | :---: |
| ![Orders](docs/screenshots/orders.png) | ![Products](docs/screenshots/products.png) |

### Keys

| Key | What it does |
| :--- | :--- |
| <kbd>F2</kbd> | Go to the search box |
| <kbd>Enter</kbd> | Add the highlighted product |
| <kbd>F4</kbd> | Type the cash received |
| <kbd>F12</kbd> | Complete the sale |
| <kbd>Ctrl</kbd> + <kbd>1</kbd> to <kbd>7</kbd> | Switch pages |

## Built with

Java 17, Swing, FlatLaf, MigLayout, MySQL 8 (JDBC) and JasperReports.

```text
src/JIAT/
  Main.java     starts the app
  Database/     connects to MySQL, makes and upgrades the tables
  Dao/          all the SQL
  Model/        products, bills, the cart
  Ui/           the window and its pages
  Report/       PDF templates
  Common/       password hashing, log file
test/JIAT/      tests that use a real MySQL server and the real window
packaging/      makes the Windows app
```

## Build from source

Open the folder in NetBeans and press Run, or:

```bash
ant clean jar
powershell -ExecutionPolicy Bypass -File packaging/package.ps1
```

The connection settings are saved in `db.properties` in the project folder or in `.pos-inventory` in your user folder. That file holds a password and is ignored by Git.

---

## 📄 License

This project is open-source and available under the [MIT License](LICENSE).
