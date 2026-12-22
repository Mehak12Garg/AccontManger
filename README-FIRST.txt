MYKHATA V2 - CORRECTED PROJECT ZIP

GitHub upload structure:
- Upload the .github folder to the ROOT of your GitHub repository.
- Upload the MyKhata folder to the ROOT of your GitHub repository.

The workflow is at .github/workflows/build-apk.yml and builds the Android project
inside MyKhata/. After pushing to main/master, open GitHub -> Actions -> Build
MyKhata APK. Download the MyKhata-debug-apk artifact from a successful run.

IMPORTANT:
1. Android INTERNET and ACCESS_NETWORK_STATE permissions have been added for Firebase.
2. Firebase cloud login/sync will NOT work until you create your own Firebase
   project, enable Email/Password Authentication, create Firestore, publish
   MyKhata/firestore.rules, and add google-services.json at MyKhata/app/google-services.json
   (or configure the GOOGLE_SERVICES_JSON GitHub Actions secret).
3. Without Firebase configuration, the app can still build and use local storage.
4. The project has not been compiled in this environment. GitHub Actions is the
   next compile/test step. If it fails, share the complete error log.
5. Back up existing khata data before replacing an installed APK.
