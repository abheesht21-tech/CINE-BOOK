# CineBook Web - deploy on Render

## What is in this zip
- `web/`        the web version (WebApp.java plus the same Models, Payments, Dao, Services layers)
- `Dockerfile`  tells Render how to build and run it
- `.dockerignore`

## 1. Add these files to your GitHub project folder
Copy the `web` folder, `Dockerfile` and `.dockerignore` into your existing project folder
(the one that already contains pom.xml). Then in the VS Code terminal:

    git add .
    git commit -m "Add web version"
    git push

## 2. Test on your own computer first (optional)
    cd web
    mvn -q package
    java -cp "target/cinebook-web.jar;target/lib/*" WebApp
Open http://localhost:8080  (on Mac/Linux use : instead of ; in the classpath)

## 3. Deploy on Render
1. render.com > sign in with GitHub
2. New > Web Service > pick your CINE-BOOK repository
3. Language: Docker  (Render finds the Dockerfile by itself)
4. Instance type: Free
5. Environment > add variable  ADMIN_PASSWORD = a password you choose
6. Create Web Service. After a few minutes you get https://something.onrender.com

Login: username admin, password = the ADMIN_PASSWORD you set (admin123 if you set nothing).

## Free plan notes
- The app sleeps when idle; the first visit afterwards takes about a minute.
- The database is reset when the app restarts (free disk is temporary). Fine for a demo.
