# GitHub Actions Workflows - BPMN Approval System

This directory contains automated workflows for CI/CD and code quality analysis.

## Available Workflows

### 1. Build & Quality Scan (sonarqube-analysis.yml)

Automated build, test, and code quality scanning for BPMN-JVA21-CMNDA and BPMN-ANG20-CMNDA.

**Triggers:**

- Push to main, master, develop branches
- Pull requests to these branches

**BPMN-JVA21-CMNDA Job (Spring Boot + Camunda):**

1. Checkout code
2. Setup Java 21
3. Build with Maven
4. Run unit tests
5. Generate JaCoCo coverage report
6. Run SonarQube analysis (if secrets configured)
7. Upload test reports

**Frontend Job (Angular 20):**

1. Checkout code
2. Setup Node.js 18
3. Install npm dependencies
4. Run linting
5. Run unit tests with coverage
6. Build production
7. Upload coverage report

**Required Secrets (for SonarQube):**

- `SONAR_HOST_URL`: SonarQube server URL
- `SONAR_TOKEN`: SonarQube authentication token

**Setup Instructions:**

1. Go to your GitHub repository Settings
2. Navigate to Secrets and Variables > Actions
3. Create new repository secrets:
   - Name: `SONAR_HOST_URL`
     Value: `https://sonarcloud.io` (or your SonarQube server)
   - Name: `SONAR_TOKEN`
     Value: Your SonarQube token

4. Workflow will automatically run on next push

**View Results:**

- Check "Actions" tab in GitHub for workflow run details
- Click workflow run to see logs
- SonarQube dashboard for quality gate results

## Local Development Commands

```bash
# Backend (port 8080)
cd BPMN-JVA21-CMNDA
mvn spring-boot:run

# Frontend (port 4200)
cd BPMN-ANG20-CMNDA
ng serve --proxy-config proxy.conf.json

# Run backend tests
cd BPMN-JVA21-CMNDA && mvn test

# Run frontend tests
cd BPMN-ANG20-CMNDA && ng test

# Build all
cd BPMN-JVA21-CMNDA && mvn clean package
cd BPMN-ANG20-CMNDA && ng build --configuration production
```

## Manual Workflow Trigger

1. Go to "Actions" tab in GitHub
2. Select workflow name (e.g., "Build & Quality Scan")
3. Click "Run workflow" button
4. Monitor execution in Actions tab

## Workflow Artifacts

After each workflow run, the following artifacts are available:

- **Test Reports**: XML test result files (JUnit / Karma)
- **Coverage Reports**: JaCoCo HTML report (BPMN-JVA21-CMNDA), lcov (BPMN-ANG20-CMNDA)

Download artifacts by clicking on workflow run and scrolling to "Artifacts" section.

## Troubleshooting Workflows

### Workflow fails due to missing secrets

- Add required secrets to repository settings
- Verify secret values are correct

### Workflow fails during build

- Check build logs in GitHub Actions
- Ensure code builds locally with: `cd BPMN-JVA21-CMNDA && mvn clean package`
- Fix any build errors before pushing

### SonarQube analysis fails

- Verify SONAR_TOKEN is valid
- Check SONAR_HOST_URL is correct
- Ensure `sonar-project.properties` exists in BPMN-JVA21-CMNDA/

---

**Project**: BPMN Approval System
