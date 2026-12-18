// Jenkins pipeline for the Insurance Policy and Claims Management System.
// Stages mirror how the project actually builds: compile and test the
// Spring Boot service with Maven, package the jar, and build the Docker
// image when Docker is available on the agent.
pipeline {
    agent any

    tools {
        jdk 'jdk17'
        maven 'maven3'
    }

    options {
        timestamps()
        disableConcurrentBuilds()
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Compile') {
            steps {
                sh 'mvn -B compile'
            }
        }

        stage('Test') {
            steps {
                sh 'mvn -B test'
            }
            post {
                always {
                    junit 'target/surefire-reports/*.xml'
                }
            }
        }

        stage('Package') {
            steps {
                sh 'mvn -B package -DskipTests'
                archiveArtifacts artifacts: 'target/*.jar', fingerprint: true
            }
        }

        stage('Docker Build') {
            when {
                expression {
                    return sh(script: 'command -v docker', returnStatus: true) == 0
                }
            }
            steps {
                sh 'docker build -t insurance-claims-service .'
            }
        }
    }

    post {
        success {
            echo 'Insurance Claims pipeline completed successfully.'
        }
        failure {
            echo 'Insurance Claims pipeline failed - check the stage logs above.'
        }
    }
}
