# KafeUM — Universiti Malaya Campus Food-Stall Ordering & AI Promo System

**Course:** Fundamentals of Programming (FOP) — Track 5: Business & Productivity  
**Backend:** Pure Java (`Main.java` using `com.sun.net.httpserver.HttpServer`, plain arrays with counters, OOP inheritance/polymorphism, custom exceptions, and `.txt` File I/O — zero `java.util.*` collections)  
**Frontend:** HTML5, Tailwind CSS, and Vanilla JavaScript (`index.html`)  

## Acknowledgments & API Support
* **ILMUcode API Support:** This project's AI Sales & Meal Advisor feature is powered by the **ILMUcode API**, generously supported by **ILMUcode** (YTL AI Labs) for Universiti Malaya students. The ILMUcode API is integrated directly into the Java backend (`AiAdvisorHandler` at `/api/ai-advise`), requiring no manual API key input from users.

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
```bash
javac Main.java
java Main
```
Open `http://localhost:8080` in your browser.
