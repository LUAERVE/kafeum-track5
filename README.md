# KafeUM — Universiti Malaya Campus Food-Stall Ordering & AI Promo System

A multi-stall campus food ordering, stall management, and AI-assisted promotion system built for the **Universiti Malaya Fundamentals of Programming (FOP)** course (**Track 5: Business & Productivity**).

**Course:** Fundamentals of Programming (FOP) — Track 5: Business & Productivity  
**Backend:** Pure Java (`Main.java` using `com.sun.net.httpserver.HttpServer`, plain arrays with counters, OOP inheritance/polymorphism, custom exceptions, and `.txt` File I/O — zero `java.util.*` collections)  
**Frontend:** HTML5, Tailwind CSS, and Vanilla JavaScript (`index.html`)  

## Acknowledgments & API Support
* **ILMUcode API Support:** This project's AI Sales & Meal Advisor feature is powered by the **ILMUcode API**, generously supported by **ILMUcode** (YTL AI Labs) for Universiti Malaya students. The ILMUcode API is integrated directly into the Java backend (`AiAdvisorHandler` at `/api/ai-advise`), requiring no manual API key input from users.

## Key Features

* **Multi-Stall Student Ordering:** Browse menus across 6 UM residential college cafes (`KK4`, `KK5`, `KK7`, `KK10`, `KK11`, `KK12`), filter by item type, apply the 10% UM student subsidy, and place live orders.
* **Smart Menu Price Auto-Picker:** Calculates a per-meal target from a student's daily food budget and recommends optimal in-stock combinations.
* **Stall Pickup Map & Matric-Verified Reviews:** Displays residential college pickup counter directions via Google Maps after checkout and records student reviews tagged with their UM Matric Number.
* **Stall Admin Dashboard:** Allows stall operators to advance order statuses (`PREPARING` -> `READY FOR PICKUP` -> `COMPLETED`), restock dishes, and add or remove menu items.
* **AI Promo Advisor:** Analyzes item sales velocity and remaining stock to suggest bundle promotions, supporting the Google Gemini API online with an automatic built-in statistical fallback.

## Project Structure
```text
├── Main.java          # Java HttpServer backend, business rules, plain arrays, custom exceptions & File I/O
├── index.html         # Web GUI for Students & Stall Admins + ILMUcode AI Advisor + Data Export
├── Dockerfile         # Container configuration for Render.com deployment
├── README.md          # Project documentation & acknowledgments
└── data/
    ├── users.txt      # Registered student & stall admin accounts
    ├── menu.txt       # Campus food & beverage items (FoodItem, BeverageItem, ComboMeal)
    ├── orders.txt     # Student order records & live fulfillment status
    ├── reviews.txt    # Verified student ratings & reviews
    └── ai_log.txt     # Timestamped ILMUcode AI Advisor prompts and responses
```

## How to Run Locally

1. Ensure **Java JDK 17+** is installed.
2. Open a terminal in the project folder and compile the backend:

   ```bash
   javac Main.java
   ```
3. Start the server:

   ```bash
   java Main
   ```
4. Open **`http://localhost:8080`** in your web browser.

## Demo Login Credentials

* **Student Account:** Enter any valid 7–9 digit UM Matric Number (e.g., `25001263` or `25000334`).
* **Stall Admin Account:**
  * **Username:** `admin_kafekk7` *(also works for `kk4`, `kk5`, `kk10`, `kk11`, `kk12`)*
  * **Password:** `password_kafe(kk7)` *(matches the cafe suffix in parentheses)*
