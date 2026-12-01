pipeline {
    agent any

    options {
        skipDefaultCheckout()
        disableConcurrentBuilds()
        timeout(time: 40, unit: 'MINUTES')
    }

    triggers {
        pollSCM('* * * * *')
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }
        stage('Test') {
            steps {
                sh 'docker build --progress=plain --target test --build-arg CI_RUN="$BUILD_TAG" -t task-manager-test:local .'
            }
        }
        stage('Build') {
            steps {
                sh 'docker build --progress=plain --build-arg CI_RUN="$BUILD_TAG" -t task-manager:local .'
            }
        }
        stage('Deploy') {
            steps {
                sh 'docker compose up -d --no-build --wait --wait-timeout 180'
            }
        }
        stage('Smoke test') {
            steps {
                sh 'docker compose ps'
                sh 'docker compose exec -T app curl -fsS -o /dev/null http://127.0.0.1:8081/'
                sh 'docker compose exec -T app curl -fsS http://127.0.0.1:8081/api/tasks'
                echo 'Application and database are responding.'
            }
        }
    }

    post {
        success {
            echo 'CI/CD completed: http://localhost:8081'
        }
        failure {
            sh 'docker compose logs --tail=50 app db || true'
            echo 'CI/CD failed. Check the failed stage.'
        }
    }
}
