pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
        timeout(time: 45, unit: 'MINUTES')
    }

    environment {
        ANDROID_HOME = "${env.ANDROID_HOME ?: '/opt/android-sdk'}"
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Unit Tests') {
            steps {
                sh 'chmod +x gradlew'
                sh './gradlew testDebugUnitTest --stacktrace'
            }
        }

        stage('Lint') {
            steps {
                sh './gradlew lintDebug --stacktrace'
            }
        }

        stage('Build Debug APK') {
            steps {
                sh './gradlew assembleDebug --stacktrace'
            }
        }

        stage('Build Release APK') {
            steps {
                sh './gradlew assembleRelease --stacktrace'
            }
        }

        stage('Archive Artifacts') {
            steps {
                archiveArtifacts artifacts: 'app/build/outputs/apk/**/*.apk', fingerprint: true, allowEmptyArchive: true
                junit allowEmptyResults: true, testResults: '**/build/test-results/**/*.xml'
            }
        }
    }

    post {
        always {
            cleanWs()
        }
        success {
            echo 'Build successful!'
        }
        failure {
            echo 'Build failed. Check logs.'
        }
    }
}
