FROM eclipse-temurin:17-jdk-alpine
WORKDIR /app
COPY Main.java index.html ./
COPY data ./data
RUN javac Main.java
EXPOSE 8080
CMD ["java", "Main"]
