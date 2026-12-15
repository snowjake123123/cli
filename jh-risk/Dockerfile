FROM jiufire-acr-registry.cn-hangzhou.cr.aliyuncs.com/jiufire/basic/jdk:17

# 设置工作目录
WORKDIR /app

# 将构建的jar文件复制到容器中
COPY jh-risk-biz/target/jh-risk-biz.jar app.jar

# 暴露应用内部端口（Spring Boot应用实际监听的端口）
EXPOSE 8077

# 设置时区环境变量
ENV TZ=Asia/Shanghai

ENV USER_TIMEZONE="-Duser.timezone=Asia/Shanghai"

# 设置JVM启动参数（可选）
ENV JAVA_OPTS="\
-XX:MaxMetaspaceSize=512m \
-XX:+UseG1GC \
-XX:+UseContainerSupport \
-XX:InitialRAMPercentage=50.0 \
-XX:MaxRAMPercentage=75.0 \
-XX:+HeapDumpOnOutOfMemoryError \
-XX:HeapDumpPath=/tmp"

# 启动Spring Boot应用
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS $USER_TIMEZONE -jar /app/app.jar"]