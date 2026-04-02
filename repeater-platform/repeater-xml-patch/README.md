# JVM-Sandbox Repeater XML 录制回放补丁

## 问题

官方 Repeater HTTP 插件只适配 JSON/Form 表单，对 `Content-Type: application/xml` / `text/xml` 的请求体录制不完整。

## 解决方案

通过替换 HTTP 插件 JAR 中的 3 个类文件，增加 XML 支持：
- `HttpRequestInvoke` → 增加 XML content-type 判断和 body 读取
- `HttpServletRequestWrapper` → 缓存请求体支持多次读取
- `ServletInputStreamWrapper` → 包装 ByteArrayInputStream

## 方案一：在线修补（推荐）

直接从部署的 JAR 中反编译、修改、替换类文件，无需完整构建环境。

### 步骤 1：定位 JAR

Repeater 插件 JAR 位于目标机器上：
```
~/.sandbox-module/repeater-plugin-http.jar
```

### 步骤 2：反编译 JAR

```bash
# 在目标机器上执行
mkdir -p /tmp/repeater-patch
cd /tmp/repeater-patch

# 解压 JAR
cp ~/.sandbox-module/repeater-plugin-http.jar .
jar -xf repeater-plugin-http.jar

# 反编译 HttpRequestInvoke.class（需要 javap 或 CFR/jad）
# 先用 javap 看类结构
javap -p -c com/alibaba/jvm/sandbox/repeater/plugin/http/HttpRequestInvoke.class > HttpRequestInvoke.txt
```

### 步骤 3：修改源码

根据反编译结果，参照本项目的 `HttpRequestInvoke.java.patch` 对源码进行修改。
核心修改点：

1. **录制时增加 XML 判断**：
```java
// 原始代码只判断 JSON/Form
if (contentType != null && (contentType.contains("application/json") 
    || contentType.contains("application/x-www-form-urlencoded"))) {
    body = IOUtils.toString(request.getInputStream(), "UTF-8");
}

// 改为同时支持 XML
if (contentType != null && (contentType.contains("application/json")
    || contentType.contains("application/x-www-form-urlencoded")
    || contentType.contains("multipart/form-data")
    || contentType.contains("application/xml")
    || contentType.contains("text/xml"))) {
    body = IOUtils.toString(wrapper.getInputStream(), "UTF-8");
}
```

2. **回放时增加 XML body 写入**：
```java
// 原始代码只处理 JSON 回放
// 改为同时支持 XML：直接用 wrapper.setBody(body) 写入
if (StringUtils.isNotEmpty(body)) {
    wrapper.setBody(body);
}
```

3. **使用可缓存的 HttpServletRequestWrapper**：
```java
// 录制时：
HttpServletRequestWrapper wrapper = new HttpServletRequestWrapper(request);
parameters[0] = wrapper;
String body = wrapper.getCachedBody();

// 回放时：
HttpServletRequestWrapper wrapper = new HttpServletRequestWrapper(request);
wrapper.setBody(recordedBody);
wrapper.setContentType(recordedContentType);
parameters[0] = wrapper;
```

### 步骤 4：编译并替换

```bash
# 编译修改后的 Java 文件（需要 servlet-api 和 repeater JAR 在 classpath）
javac -cp "servlet-api.jar:repeater-plugin-http.jar" \
  com/alibaba/jvm/sandbox/repeater/plugin/http/HttpRequestInvoke.java \
  com/alibaba/jvm/sandbox/repeater/plugin/http/wrapper/HttpServletRequestWrapper.java \
  com/alibaba/jvm/sandbox/repeater/plugin/http/wrapper/ServletInputStreamWrapper.java

# 更新 JAR（替换.class 文件）
jar -uf repeater-plugin-http.jar \
  com/alibaba/jvm/sandbox/repeater/plugin/http/HttpRequestInvoke.class \
  com/alibaba/jvm/sandbox/repeater/plugin/http/wrapper/HttpServletRequestWrapper.class \
  com/alibaba/jvm/sandbox/repeater/plugin/http/wrapper/ServletInputStreamWrapper.class

# 备份原 JAR
cp ~/.sandbox-module/repeater-plugin-http.jar ~/.sandbox-module/repeater-plugin-http.jar.bak

# 替换 JAR
cp repeater-plugin-http.jar ~/.sandbox-module/

# 重启 sandbox
cd ~/.sandbox/bin
./sandbox.sh -p <PID> -uninstall
./sandbox.sh -p <PID> -install
```

---

## 方案二：从源码构建（完整）

### 步骤 1：克隆 Repeater 源码

```bash
git clone https://github.com/alibaba/jvm-sandbox-repeater.git
cd jvm-sandbox-repeater
```

### 步骤 2：替换源文件

用本项目中的 3 个 Java 文件替换对应源文件：
- `repeater-plugins/http-plugin/src/main/java/.../http/HttpRequestInvoke.java`
- `repeater-plugins/http-plugin/src/main/java/.../http/wrapper/HttpServletRequestWrapper.java`
- `repeater-plugins/http-plugin/src/main/java/.../http/wrapper/ServletInputStreamWrapper.java`

### 步骤 3：构建

```bash
mvn clean package -DskipTests -pl repeater-plugins/http-plugin -am
```

### 步骤 4：部署

构建产物位于：
```
repeater-plugins/http-plugin/target/repeater-plugin-http.jar
```

替换到目标机器的 `~/.sandbox-module/` 目录并重启 sandbox。

---

## 平台侧适配

平台已完全兼容，无需修改。原因：

1. **录制解析** (`data_parser.py:358`)：
   - 从 Hessian 反序列化的 `entranceInvocation.body` 中提取请求体
   - XML 字符串会被原样保存到 `Recording.request_body`

2. **回放发送** (`repeater_client.py:124`)：
   - `direct_http_replay()` 用 `content=body.encode()` 发送原始字节
   - XML 字符串原样发送，不经过 JSON 序列化

3. **Content-Type 透传** (`replays.py:849-851`)：
   - 从录制的 `contentType` 字段设置请求头
   - `application/xml` / `text/xml` 会正确传递
