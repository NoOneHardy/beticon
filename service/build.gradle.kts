import org.gradle.api.tasks.testing.logging.TestExceptionFormat

plugins {
  java
  alias(libs.plugins.spring.boot)
  alias(libs.plugins.spring.dependency.management)
  alias(libs.plugins.spotless)
}

configurations {
  compileOnly {
    extendsFrom(configurations.annotationProcessor.get())
  }
}

dependencies {
  implementation(platform(libs.spring.modulith.bom))
  testImplementation(platform(libs.spring.modulith.bom))
  implementation(libs.spring.modulith.api)
  testImplementation(libs.spring.modulith.starter.test)

  runtimeOnly(libs.mysql.connector)
  runtimeOnly(libs.flyway.mysql)

  implementation(libs.spring.boot.starter.web)
  implementation(libs.spring.boot.starter.actuator)
  implementation(libs.spring.boot.starter.validation)
  implementation(libs.spring.boot.starter.data.jpa)
  implementation(libs.spring.boot.starter.security)
  implementation(libs.spring.boot.starter.flyway)

  implementation(libs.io.jsonwebtoken.jjwt.api)
  implementation(libs.io.jsonwebtoken.jjwt.impl)
  implementation(libs.io.jsonwebtoken.jjwt.jackson)

  implementation(libs.mapstruct)
  annotationProcessor(libs.mapstruct.processor)

  compileOnly(libs.lombok)
  annotationProcessor(libs.lombok)
  annotationProcessor(libs.lombok.mapstruct.binding)

  testCompileOnly(libs.lombok)
  testAnnotationProcessor(libs.lombok)
  testAnnotationProcessor(libs.lombok.mapstruct.binding)

  implementation(libs.slf4j.api)

  testImplementation(libs.spring.boot.starter.test)
  testImplementation(libs.spring.security.test)
  testImplementation(libs.spring.boot.webmvc.test)
  testImplementation(libs.spring.boot.data.jpa.test)
  testRuntimeOnly(libs.h2)

  implementation(libs.angus.mail)
}

tasks.withType<Test> {
  useJUnitPlatform()
  testLogging {
    events("failed")
    exceptionFormat = TestExceptionFormat.FULL
  }
}

spotless {
  java {
    eclipse().configFile("config/eclipse-formatter.xml")
    removeUnusedImports()
    trimTrailingWhitespace()
    endWithNewline()
  }
}

tasks.register("lint") {
  description = "Lints project"
  group = "verification"
  dependsOn(tasks.named("spotlessCheck"))
}
