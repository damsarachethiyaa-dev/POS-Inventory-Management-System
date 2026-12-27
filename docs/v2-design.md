# Version 2 design

**Goal:** a till a shop can really use: one window, quick selling, correct stock, bills that can always be reprinted.

**Look:** direction C, chosen from three samples: light Windows 11 style, sale in the centre, payment and number pad on the right, black for the main action. Calm motion only.

**Approaches considered**
- Restyle the eight NetBeans forms. Smallest change, but keeps eight windows, fixed pixel layouts and SQL inside button handlers.
- Rebuild as a web app. Loses the point of the project (a Java Swing desktop app).
- **Chosen:** keep Java Swing, MySQL, FlatLaf and JasperReports; rewrite the screens as one window over a small data layer.

**Structure:** `Main` starts the app, `Database` connects and upgrades the tables, `Dao` holds all SQL, `Model` the plain data, `Ui` the screens, `Report` the PDFs.

**Data rules**
- Upgrades only add tables and columns. Existing rows are kept and version 1 can still open the same database.
- A sale, its items and the stock change are saved together or not at all. Stock never goes below zero.
- Each bill keeps its own copy of the product name and price, so later edits or deletes never change old bills.
- Cancelling a bill puts its stock back and removes it from the sales figures. The bill itself stays.

**Roles:** Admin does everything. Cashier can sell, see and reprint bills, and add or edit customers.

**Not included:** discounts, tax, barcodes, several shops.
