# KafeUM — Universiti Malaya Campus Food-Stall Ordering & AI Promo System (FOP Track 5)

## 1. Does the FOP Project Template Require GitHub or Render Hosting?

**No.** According to `FOP_Project_Report_Template.pdf` (Part A, Sections 2–6):

* **Mandatory Submission:** Compress the complete project (Java backend, frontend, and `.txt` files) into **one `.zip` file** named `GroupNo_TrackNo_ProjectName.zip` (e.g., `G05_T5_KafeUM.zip`), along with your `.docx`/`.pdf` report and a 5–7 minute recorded video.
* **Why GitHub + Render Is Still Great:** Hosting your Java `HttpServer` backend + `index.html` on Render as a **Web Service** lets teammates and friends test live multi-laptop orders and reviews over the internet, while keeping 100% of your logic inside `Main.java`.

---

## 2. How to Upload to GitHub & Deploy on Render (Web Service)

### Step 1: Put All 4 Files Into One Folder on Your Computer

Create a folder named `KafeUM` containing:

1. `Main.java` (Java backend: `HttpServer`, plain arrays + counters, `MenuItem` inheritance, custom exceptions, `.txt` File I/O)
2. `index.html` (Frontend GUI)
3. `Dockerfile` (Tells Render how to compile and run `Main.java`)
4. `README.md` (Run instructions)

### Step 2: Upload to a Public GitHub Repository

1. Go to [github.com](https://github.com) and click **New repository** (`kafeum-track5`, set to **Public**).
2. Click **uploading an existing file** on the repository page.
3. Drag and drop `Main.java`, `index.html`, `Dockerfile`, and `README.md` into the browser and click **Commit changes**.
4. Copy your repository URL (`https://github.com/LUAERVE/kafeum-track5`).

### Step 3: Connect on Render ("New Web Service" Screen)

1. On Render's **Configure and deploy your new Web Service** screen, stay on **Public Git Repository**.
2. Paste `https://github.com/LUAERVE/kafeum-track5` into the input box and click **Connect ->**.
3. Fill in the settings:
   * **Name:** `kafeum-track5`
   * **Language / Runtime:** `Docker` (Render detects `Dockerfile` automatically)
   * **Instance Type:** `Free`
4. Click **Deploy Web Service**. Once live, every laptop or phone opening your `.onrender.com` URL shares the same live orders, menu updates, and reviews!

---

## 3. How to Run Locally (For Your Lecturer & Video Demo)

Open a terminal inside the project folder and run:

```
javac Main.java
java Main
```

Then open **`http://localhost:8080`** in any browser. On startup, `Main.java` automatically creates and reloads `users.txt`, `menu.txt`, `orders.txt`, and `reviews.txt` in the project directory.