# Selenium Automation Project

## Overview
This project is designed for Selenium automation testing, providing a framework to test web applications efficiently. It includes utilities for WebDriver management and test cases for verifying login functionality.

## Project Structure
```
selenium-automation-project
├── src
│   ├── main
│   │   └── java
│   │       └── com
│   │           └── example
│   │               └── utils
│   │                   └── WebDriverFactory.java
│   └── test
│       └── java
│           └── com
│               └── example
│                   └── tests
│                       └── LoginTest.java
├── pom.xml
└── README.md
```

## Setup Instructions
1. **Clone the repository**:
   ```
   git clone <repository-url>
   cd selenium-automation-project
   ```

2. **Install Maven**: Ensure that Maven is installed on your machine. You can download it from [Maven's official website](https://maven.apache.org/download.cgi).

3. **Build the project**: Run the following command to build the project and download the necessary dependencies:
   ```
   mvn clean install
   ```

4. **Run the tests**: Execute the tests using the following command:
   ```
   mvn test
   ```

## Usage Guidelines
- The `WebDriverFactory` class provides methods to create WebDriver instances for different browsers. You can specify the browser type when calling the `createWebDriver(String browser)` method.
- The `LoginTest` class contains test methods for validating the login functionality. You can add more test cases as needed.
- Place manual test case files in the `manual-test-cases/` folder. The agent reads `.txt` files from this folder and generates automation scripts in the `generated/` folder.

## OpenAI Integration
If you set the `OPENAI_API_KEY` environment variable, the agent will use OpenAI to generate more complete automation scripts.

- Windows PowerShell:
  ```powershell
  $env:OPENAI_API_KEY = "your_api_key_here"
  ```
- macOS/Linux:
  ```bash
  export OPENAI_API_KEY="your_api_key_here"
  ```

Optional environment variables:
- `OPENAI_API_BASE` — custom API base URL if you use a proxy or private deployment
- `OPENAI_MODEL` — model name (default: `gpt-4o-mini`)

If the API key is not available or the OpenAI call fails, the agent falls back to local code generation.

## Running the Automation Agent
1. Build the project:
   ```bash
   mvn clean compile
   ```
2. Run the automation agent using the helper script:
   ```powershell
   .\generate-tests.bat
   ```

This will read all `.txt` files from `manual-test-cases/` and generate Java test classes into `src/test/java/com/example/tests`.

3. To target a single file explicitly (use a single quoted `-Dexec.args` value):
   ```bash
   mvn exec:java "-Dexec.args=manual-test-cases/login-test-case.txt src/test/java/com/example/tests/LoginTest.java"
   ```

## Tests Implemented
- **LoginTest**:
  - `testValidLogin()`: Tests a successful login scenario.
  - `testInvalidLogin()`: Tests an unsuccessful login scenario.

## Contributing
Feel free to fork the repository and submit pull requests for any improvements or additional features.