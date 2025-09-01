# build stage
FROM eclipse-temurin:20-jdk AS build
WORKDIR /app
# 複製 maven wrapper 與 pom，先安裝依賴快取
COPY mvnw .
COPY .mvn .mvn
COPY pom.xml .
RUN chmod +x mvnw
RUN ./mvnw -B -DskipTests dependency:go-offline

# 複製源碼並打包
COPY src ./src
RUN ./mvnw -B -DskipTests package

# runtime stage
FROM eclipse-temurin:17-jre
WORKDIR /app
ARG JAR_FILE=target/*.jar
COPY --from=build /app/${JAR_FILE} app.jar
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
