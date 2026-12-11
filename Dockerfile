# 第一阶段：使用 Maven 和 Java 25 编译项目
FROM maven:3.9.12-eclipse-temurin-25 AS build

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn -B clean package -DskipTests

# 第二阶段：使用轻量级 Java 25 运行环境
FROM eclipse-temurin:25-jre

WORKDIR /app

COPY --from=build /app/target/knowledgeflow-ai-0.0.1-SNAPSHOT.jar app.jar

# 创建上传文件目录
RUN mkdir -p /app/uploads/knowledge-documents

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
