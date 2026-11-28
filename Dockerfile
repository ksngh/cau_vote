FROM eclipse-temurin:21-jdk
ENV TZ=Asia/Seoul
WORKDIR /app

COPY --chmod=755 wait-for-it.sh /app/wait-for-it.sh
COPY build/libs/vote-0.0.1-SNAPSHOT.jar /app/app.jar

CMD ["/app/wait-for-it.sh", "vote_db:3306", "-s", "-t", "60", "--", "/app/wait-for-it.sh", "vote_redis:6379", "-s", "-t", "60", "--", "java", "-jar", "/app/app.jar"]
