====================================================================
 BEAN VOYAGE - Coffee Shop Management System
 Java Swing + SQLite (JDBC) - NetBeans Java Application (Ant)
====================================================================

WHAT IS IN THIS FOLDER
--------------------------------------------------------------------
src/beanvoyage/              10 Java files, all in ONE package
  BeanVoyage.java            main(), the login window, password hashing
  DatabaseConnection.java    the connection + the 18 tables + demo data
  Product.java               all 10 data classes (Product, Order, Customer,
                             User, CartItem, Ingredient, Category, ...)
  OrderDAO.java              every SQL statement in the system
  OrderService.java          the business rules + receipt text
  Theme.java                 colours, fonts, rounded button/panel, chart
  POSPanel.java              selling screen + customize/payment/receipt dialogs
  ProductPanel.java          products, recipes, inventory, customers
  OrderHistoryPanel.java     order history, kitchen display, employees, settings
  DashboardFrame.java        main window, sidebar, reports chart

Total: 10 files, about 7,500 lines (roughly 75 lines per method is NOT the
case - it is about 13 lines per method, 470 methods in total).

Libraries/sqlite-jdbc-3.50.3.0.jar   The only external JAR needed
build.xml                     Ant build (compile / jar / run)
nbproject/                    NetBeans project metadata
README.txt                    This file

The database file does NOT ship with the program. It is created
automatically the first time you run the app, at:
    BeanVoyage/database/beanvoyage.db


REQUIREMENTS
--------------------------------------------------------------------
- JDK 17 or newer (you have JDK 27 - fine)
- NetBeans with the "Java with Ant" support (any recent version)
- Windows, macOS or Linux


METHOD A (RECOMMENDED) - COPY INTO THE PROJECT YOU ALREADY MADE
--------------------------------------------------------------------
You already have a NetBeans project called BeanVoyage. Do this:

1. Close NetBeans (or just the project).
2. On disk, delete the OLD package folder inside your project:
       <your project>\src\beanvoyage
3. Copy the NEW folder from this zip into the same place:
       this zip \ src \ beanvoyage
   You should end up with exactly these 10 files:
       <your project>\src\beanvoyage\BeanVoyage.java
       <your project>\src\beanvoyage\DatabaseConnection.java
       ... and the other 8 .java files, no sub-folders.
4. Make sure the driver JAR is attached: right-click the project ->
   Properties -> Libraries -> Compile -> Add JAR/Folder ->
   pick Libraries\sqlite-jdbc-3.50.3.0.jar
   (If your project already lists sqlite-jdbc-3.54.1.0.jar, keep that
    one instead - either version works.)
5. Right-click the project -> Properties -> Sources:
       Source/Binary Format : 17 (or 21 / 27)
       Encoding             : UTF-8        <- required for the peso sign
6. Press F6.

Expected console output on the very first run:

    Starting Bean Voyage...
    Connected to database/beanvoyage.db
    All 18 tables are ready.
    Shop settings created.
    Demo accounts created (manager / cashier).
    Menu, options and ingredients created.
    Bean Voyage database is ready.

...and then the login window appears.


METHOD B (OPTIONAL) - OPEN THIS WHOLE FOLDER AS A PROJECT
--------------------------------------------------------------------
1. Copy the whole BeanVoyage folder somewhere without spaces in the path,
   for example  C:\Users\YourName\Documents\NetBeansProjects\BeanVoyage
2. NetBeans -> File -> Open Project -> select the BeanVoyage folder.
3. Press F6.

If NetBeans complains about the project metadata, use Method A instead -
it always works because it reuses the project NetBeans generated for you.


FIRST LOGIN
--------------------------------------------------------------------
    Manager :  manager  /  manager123
    Cashier :  cashier  /  cashier123

Managers see every module. Cashiers see only:
Order Taking, Order History, Customers.

To change a password: log in as manager -> Employees -> select the
account -> Reset password.


WHAT EACH SCREEN DOES
--------------------------------------------------------------------
Login            Username + password, SHA-256 hashed, role-based access.
Order Taking    Product cards showing only the drink name, its category and
                 the price (no pictures), search + category filter, a
                 customization dialog (size / sugar / ice / milk / shots /
                 add-ons), the cart, discounts, loyalty redemption,
                 Cash / GCash / Card, change computation, receipt
                 (print or save as .txt).
                 The card grid re-flows by itself: 3 columns on a wide
                 window, 2 or 1 on a narrow one, and the screens never
                 scroll sideways.
Order History    Filter by date and status, view the full ticket, void an
                 order (manager only) which returns ingredients to stock.
Customers        Loyalty members, points, point history.
Products         Add / edit / delete products, availability, recipe editor
                 per product (manager only).
Inventory        Ingredients, stock in / out, reorder levels with LOW STOCK
                 warning, recent stock movements (manager only).
Reports          Total sales, orders, items, average sale, Java2D daily
                 sales bar chart, top products, payment mix (manager only).
Employees        Staff accounts, roles, reset password, deactivate
                 (manager only).
Settings         Shop name / address / contact / tax / receipt footer /
                 loyalty rate, plus database backup and restore
                 (manager only).


LAYOUT NOTES (the fixes made in this version)
--------------------------------------------------------------------
- The product card no longer has a picture or a letter avatar. Removing it
  gives the name the full card width, so "Iced Americano" and
  "Blueberry Muffin" are no longer cut off.
- The product grid is a ScrollablePanel with a column count computed from
  the window width, so it grows and shrinks with the window instead of
  producing a horizontal scrollbar.
- Every table uses AUTO_RESIZE_ALL_COLUMNS, so columns share the free
  width instead of pushing the table sideways.
- The Customize dialog has a fixed width, its options stretch to that
  width, and the add-ons are in a 2-column grid, so no row is ever
  wider than the dialog.
- The cart table has a horizontal scrollbar policy of NEVER, and the
  Place Order button fills the panel width instead of a fixed 360px.


DEMO SCRIPT FOR YOUR DEFENCE (about 5 minutes)
--------------------------------------------------------------------
1. Login as cashier. Point out that Products, Inventory, Reports and
   Employees are missing from the sidebar (role-based access).
2. Order Taking -> click Caramel Latte -> choose Large + Oat Milk ->
   Add to cart. The price changes because of the extra charges.
3. Add a Butter Croissant (no options, goes straight to the cart).
4. Place order -> choose a customer -> Cash -> type 500 -> the change
   is computed -> Complete sale -> the receipt window opens.
5. Save the receipt as text to prove the file feature, then close it.
6. Order History -> View details -> show item + customization lines.
7. Void order as cashier -> refused. Log in as manager and void it ->
   accepted, and the milk stock goes back up in Inventory.
8. Reports -> This month -> show the chart and the payment mix.
9. Settings -> show the database path and run a backup.


HOW THE CODE IS ORGANISED
--------------------------------------------------------------------
Everything is in one package, beanvoyage, split into 10 files by
RESPONSIBILITY. Inside each file the classes are still small: one class
per job, exactly as before, just grouped so the project has 10 files.

    BeanVoyage.java            presentation   (what the user sees)
    DatabaseConnection.java    data storage   (tables + demo data)
    Product.java               data holders   (no logic at all)
    OrderDAO.java              SQL only       (PreparedStatement + ?)
    OrderService.java          business rules (validation, totals, roles)
    Theme.java                 shared look    (colours, fonts, components)
    POSPanel.java              screens
    ProductPanel.java          screens
    OrderHistoryPanel.java     screens
    DashboardFrame.java        screens

The flow never changes: a screen calls a service, the service calls a
DAO, the DAO talks to SQLite.
- No screen contains SQL.
- No DAO contains business rules or Swing code.
- No data class contains either.
- DatabaseConnection is the only place that knows the file location.


IF YOUR PROFESSOR ASKS WHY 10 FILES AND NOT 53
--------------------------------------------------------------------
"Sir, the code is the same logic, only grouped into 10 files instead of
one file per class, because the rubric prefers a smaller project. Each
file is one responsibility and the classes inside it are still small:
about 470 methods in total, about 13 lines per method on average. SQL is
only in OrderDAO.java and business rules are only in OrderService.java,
so I can point to the exact file for any question."

Useful numbers to quote:
- 10 files, about 7,500 lines, 470 methods, ~13 lines per method
- 1 external JAR only (the SQLite driver)
- 18 tables, all created with CREATE TABLE IF NOT EXISTS
- Every query uses PreparedStatement with ? parameters


COMMON DEFENCE QUESTIONS
--------------------------------------------------------------------
Q: Why SQLite and not MySQL?
A: The brief requires SQLite. It needs no server and no username or
   password, the whole database is one file, and backup is a file copy.

Q: Why are there 10 files instead of one per class?
A: The classes are grouped by responsibility. Screens are in four files,
   SQL is in one, business rules in one, data classes in one, so the
   project is easy to hand in and still easy to find things in.

Q: Where is the data stored?
A: In database/beanvoyage.db, relative to the project folder. NetBeans
   runs the app with the project folder as the working directory, so the
   same file is always found.

Q: Why hash passwords?
A: So the table never stores the real password. SHA-256 turns any text
   into a 64-character fingerprint and we compare fingerprints.

Q: How do you stop SQL injection?
A: Every query uses PreparedStatement with ? placeholders, so user input
   is treated as data, never as SQL.

Q: How do cashiers get restricted?
A: Two layers. The sidebar only adds management menus when
   user.isManager() is true, and the services re-check the role - for
   example voidOrder() refuses anyone who is not a Manager.

Q: How does stock go down automatically?
A: product_recipes stores how much of each ingredient a product uses.
   After a sale, InventoryService.deductForOrder() subtracts
   quantity_used * quantity_sold and writes an inventory_movements row.

Q: How are points computed?
A: One point per 50 pesos of the final total. The rate and the peso value
   of a point are rows in system_settings, editable in Settings.

Q: Why is the order saved in one transaction?
A: OrderDAO.save() inserts the order, all items and all customizations
   with autoCommit(false). If anything fails it rolls back, so you never
   get half an order.

Q: What is the difference between orders.status and payments?
A: status is the kitchen workflow (Pending/Preparing/Ready/Completed/Void);
   payments stores how the money was collected.

Q: Why does the product grid change its columns?
A: Because a fixed 3-column grid was wider than the window, which caused a
   horizontal scrollbar and cut-off names. The grid now counts how many
   cards of at least 180px fit in the visible width.


TROUBLESHOOTING
--------------------------------------------------------------------
"no suitable driver found for jdbc:sqlite:..."
    The JAR is not on the classpath. Project Properties -> Libraries ->
    Add JAR/Folder -> Libraries/sqlite-jdbc-...jar.

The peso sign shows as a strange character
    Project Properties -> Sources -> Encoding = UTF-8, then rebuild.

"Main class not found" when pressing F6
    Project Properties -> Run -> Main Class = beanvoyage.BeanVoyage

Nothing happens / old data looks wrong
    Delete database/beanvoyage.db and run again to get a clean demo.

The window does not appear on a headless machine
    Swing needs a graphical desktop. Run it on your own computer.

"database is locked"
    Close every running copy of the app before restoring a backup.


NOTE ON THE DATABASE
--------------------------------------------------------------------
18 tables: users, employees, categories, products, product_options,
product_option_values, product_option_links, ingredients, product_recipes,
inventory_movements, customers, orders, order_items, order_customizations,
payments, loyalty_transactions, activity_logs, system_settings.

Every table is created with CREATE TABLE IF NOT EXISTS and the demo data
is only inserted when a table is empty, so running the program twice never
duplicates or deletes anything.

The products table still has an image_path column from the first design.
The screens no longer show pictures - the column is simply not used, and
leaving it costs nothing.
