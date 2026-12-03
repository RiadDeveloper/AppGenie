# 🚀 Welcome to AppGenie! 

## 📖 Introduction

AppGenie is a powerful visual app-building tool that allows you to create mobile applications effortlessly. This guide will help you set up your environment and contribute to the AppGenie project. Whether you're running Windows, macOS, or Linux, we've got you covered!

> [!IMPORTANT]
> Make sure you have **Java JDK 17** installed. The latest Google Cloud SDK (`app-engine-java`) development server requires Java 17 (class file version 61.0).

---

## 🛠️ Setup Instructions

### Windows Setup

1. **Install Prerequisites**:
   - **Java JDK 17**: Download and install from [Oracle](https://www.oracle.com/java/technologies/downloads/#java17) or [Eclipse Temurin](https://adoptium.net/temurin/releases/?version=17).
   - **Apache Ant**: Download from the [Apache Ant website](https://ant.apache.org/bindownload.cgi) and add `bin` to your `PATH`.
   - **Google Cloud SDK**: Install the [Google Cloud CLI](https://cloud.google.com/sdk/docs/install) and run `gcloud components install app-engine-java`.
   - **Git**: Ensure Git is installed for version control ([Download Git](https://git-scm.com/downloads)).

2. **Clone the Repository**:
   Open your terminal or PowerShell and run:
   ```bash
   git clone https://github.com/RiadDeveloper/AppGenie-Test-V2.git
   cd AppGenie-Test-V2
   ```

3. **Initialize Git Submodules**:
   This step pulls in the required submodules (Blockly, Picrin, etc.):
   ```bash
   git submodule update --init
   ```

4. **Prepare Your Environment**:
   Create a `.gitignore` file if needed:
   ```bash
   cp sample-.gitignore .gitignore
   ```

5. **Generate Authentication Key**:
   Navigate to the `appinventor` directory and create the auth key:
   ```bash
   cd appinventor
   ant MakeAuthKey
   ```

6. **Build the Project**:
   From inside the `appinventor` directory, compile the project:
   ```bash
   ant
   ```

7. **Run the Development Server**:
   From inside the `appinventor` directory:
   ```bash
   java_dev_appserver --port=8888 --address=0.0.0.0 appengine/build/war/
   ```
   *(Or from the repository root directory: `java_dev_appserver --port=8888 --address=0.0.0.0 appinventor/appengine/build/war/`)*

8. **Run the Build Server** (in a separate terminal):
   ```bash
   cd appinventor/buildserver
   ant RunLocalBuildServer
   ```

9. **Access the Application**:
   Open a web browser and navigate to:  
   [http://localhost:8888/](http://localhost:8888/)

---

### macOS Setup

1. **Install Prerequisites**:
   - **Java JDK 17**: Install via [Homebrew](https://brew.sh/):
     ```bash
     brew install openjdk@17
     ```
   - **Apache Ant**:
     ```bash
     brew install ant
     ```
   - **Google Cloud SDK**:
     ```bash
     brew install --cask google-cloud-sdk
     gcloud components install app-engine-java
     ```
   - **Git**:
     ```bash
     brew install git
     ```

2. **Clone the Repository**:
   ```bash
   git clone https://github.com/RiadDeveloper/AppGenie-Test-V2.git
   cd AppGenie-Test-V2
   ```

3. **Initialize Git Submodules**:
   ```bash
   git submodule update --init
   ```

4. **Prepare Your Environment**:
   ```bash
   cp sample-.gitignore .gitignore
   ```

5. **Generate Authentication Key**:
   ```bash
   cd appinventor
   ant MakeAuthKey
   ```

6. **Build the Project**:
   ```bash
   ant
   ```

7. **Run the Development Server**:
   ```bash
   java_dev_appserver.sh --port=8888 --address=0.0.0.0 appengine/build/war/
   ```
   *(Or from root: `java_dev_appserver.sh --port=8888 --address=0.0.0.0 appinventor/appengine/build/war/`)*

8. **Run the Build Server** (in a separate terminal):
   ```bash
   cd appinventor/buildserver
   ant RunLocalBuildServer
   ```

9. **Access the Application**:
   Open a web browser and go to:  
   [http://localhost:8888/](http://localhost:8888/)

---

### Linux Setup

1. **Install Prerequisites**:
   - **Java JDK 17**:
     ```bash
     sudo apt-get update
     sudo apt-get install openjdk-17-jdk
     ```
   - **Apache Ant**:
     ```bash
     sudo apt-get install ant
     ```
   - **Google Cloud SDK**:
     Install the Google Cloud SDK and install the Java component:
     ```bash
     gcloud components install app-engine-java
     ```
   - **Git**:
     ```bash
     sudo apt-get install git
     ```

2. **Clone the Repository**:
   ```bash
   git clone https://github.com/RiadDeveloper/AppGenie-Test-V2.git
   cd AppGenie-Test-V2
   ```

3. **Initialize Git Submodules**:
   ```bash
   git submodule update --init
   ```

4. **Prepare Your Environment**:
   ```bash
   cp sample-.gitignore .gitignore
   ```

5. **Generate Authentication Key**:
   ```bash
   cd appinventor
   ant MakeAuthKey
   ```

6. **Build the Project**:
   ```bash
   ant
   ```

7. **Run the Development Server**:
   Start the AppGenie server using the Google Cloud SDK:
   ```bash
   java_dev_appserver.sh --port=8888 --address=0.0.0.0 appengine/build/war/
   ```
   *(Or from root: `java_dev_appserver.sh --port=8888 --address=0.0.0.0 appinventor/appengine/build/war/`)*

8. **Run the Build Server** (in a separate terminal):
   ```bash
   cd appinventor/buildserver
   ant RunLocalBuildServer
   ```

9. **Access the Application**:
   Open a web browser and navigate to:  
   [http://localhost:8888/](http://localhost:8888/)

---

## 🛠️ Need Help?

Join our community at the [AppGenie Forum](https://community.appinventor.mit.edu/) for support and collaboration. Let’s build amazing apps together!
