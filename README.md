# RestfulToolkit-air

> 一套 IntelliJ IDEA 的 RESTful 服务开发辅助工具集 —— RestfulToolkit 的维护分支，
> 支持 IntelliJ IDEA 2022.2 ~ 2026.3，搜索窗口从 2022.3 起使用工具栏筛选与紧凑接口列表。

原项目：[mrmanzhaow/RestfulToolkit](https://github.com/mrmanzhaow/RestfulToolkit)

## 目录

- [兼容性](#兼容性)
  - [版本号规则](#版本号规则)
- [安装](#安装)
- [功能一览](#功能一览)
- [详细功能](#详细功能)
  - [1. 按 URL 导航到方法定义](#1-按-url-导航到方法定义go-to-service)
    - [大项目的接口过滤与刷新](#大项目的接口过滤与刷新)
  - [2. Services Tree 工具窗口](#2-services-tree-工具窗口)
  - [3. 内置 HTTP 请求工具](#3-内置-http-请求工具)
  - [4. Controller 方法上的复制生成动作](#4-controller-方法上的复制生成动作)
  - [5. 实体类转换与 JSON 格式化](#5-实体类转换与-json-格式化)
- [框架与语言支持](#框架与语言支持)
- [端口与上下文路径的读取规则](#端口与上下文路径的读取规则)
- [已知限制](#已知限制)
- [与上游的差异](#与上游的差异)
- [本地开发与构建](#本地开发与构建)
- [项目结构](#项目结构)
- [许可证与致谢](#许可证与致谢)

## 兼容性

| 项目 | 要求 |
| --- | --- |
| IDE | IntelliJ IDEA 2022.2 (build 222) ~ 2026.3 (build 263.\*)，Ultimate / Community 均可 |
| JDK | 构建使用 **JDK 21**；插件字节码为 **Java 17**，运行使用对应 IDEA 自带的 JBR（2022.2 起为 17，2024.2 起为 21） |
| Gradle | Wrapper 9.0.0 |
| 插件平台 | JetBrains IntelliJ Platform Gradle Plugin 2.13.0 |
| 依赖插件 | Java、Kotlin、Properties、YAML（IDEA 内置，无需额外安装） |

插件 ID `com.fengjianliang.restful.toolkit`，当前版本 `1.1.0`。Java 源码包名沿用上游的 `com.zhaow.*`。

搜索窗口使用以下规则，**安装范围和界面切换是两项独立判断**：

| IDE 版本 | 搜索窗口 |
| --- | --- |
| 2022.2（222） | 原有布局，保留输入提示、模块和 HTTP 方法下拉 |
| 2022.3（223）及以上 | 顶部工具栏筛选、完整宽度搜索框、HTTP 方法文字标识、URL / Controller 分列、底部源码位置 |
| 2022.2 之前 / 2026.3 之后 | 不在此版本插件的安装范围内 |

判断只看 build 基线，不看 New UI / Classic UI：平台里回答"当前是不是 New UI"的
`ExperimentalUI` 是 `@ApiStatus.Internal`，插件校验器会直接报"Internal API is used"，而 SDK 里没有公开的替代
（`JBUI` / `UIUtil` / `UISettings` / `UIService` 都查不到这个开关）。去读 `ExperimentalUI` 自己存的那几个
`PropertiesComponent` 键虽然算"公开 API"，但等于依赖别人的私有状态，版本一变就静默失效，所以也没走这条路。
代价是：2022.3 及以上即使切到 Classic UI，也会用这套工具栏布局 —— 只是外观差异，功能一致。

### 版本号规则

本插件自 `1.0.0` 起使用**独立版本线**，不再跟随上游的 2.x 编号，按语义化版本递增：

| 位 | 何时递增 |
| --- | --- |
| 主版本（`1.x.x`） | 不兼容变更：适配新的 IDE 平台大版本线、移除或重做现有功能 |
| 次版本（`x.1.x`） | 向后兼容的新功能：新的注解识别、新的生成动作 |
| 修订号（`x.x.1`） | 向后兼容的问题修复 |

`1.0.0` 对应上游 RestfulToolkit `2.1.6`（及其修复分支）之后的维护版本；本分支的改动从 1.0.0 起单独记账。
市场页面的更新说明只保留精简条目，上游 1.0.3 ~ 2.1.6 的完整原始记录存档在本 README 末尾「上游版本历史」。

## 安装

**方式一：插件市场**

`Settings/Preferences ▸ Plugins ▸ Marketplace` 搜索 **RestfulToolkit-air**，安装后重启 IDE。
市场页面：https://plugins.jetbrains.com/plugin/35100-restfultoolkit-air

**方式二：本地构建后安装**

```bash
./gradlew buildPlugin          # 产物在 build/distributions/RestfulToolkit-air-1.1.0.zip
```

然后 `Settings ▸ Plugins ▸ ⚙ ▸ Install Plugin from Disk...` 选择该 zip。

**方式三：源码直接调试**

```bash
./gradlew runIde               # 启动带本插件的沙箱 IDE
```

## 功能一览

| 功能 | 入口 | 快捷键 |
| --- | --- | --- |
| 按 URL 跳转到方法定义 | `Navigate ▸ Go to ▸ Service` | `Ctrl + \`、`Ctrl + .` 或 `Ctrl + Alt + N` |
| Services Tree 工具窗口 | 右侧工具窗口条 `RestfulToolkit` | — |
| RESTful 动作快捷面板 | `Edit ▸ Popup RESTful Toolkit ...` | `Alt + Shift + R` |
| 复制完整 URL / 相对 URL / 请求体 JSON / 查询参数 | 编辑器右键 ▸ `RestfulToolkit` 子菜单 | — |
| Convert to JSON / (Compressed) / Bulk Value | 编辑器右键 | — |
| 格式化 JSON | 服务详情面板文本区 | `Ctrl + Enter`（macOS `Command + Enter`） |

## 详细功能

### 1. 按 URL 导航到方法定义（Go to Service）

按 `Ctrl + \`（或 `Ctrl + .`、`Ctrl + Alt + N`）打开搜索框，输入 URL 即可直达对应的 Controller 方法。

- **剪贴板自动填充**：编辑器内无选区时，若剪贴板内容以 `http` 开头，会自动截取路径部分填入搜索框（最长 120 字符）。
- **自动清洗输入**：粘贴完整地址时会自动去掉协议、host、端口和 `?` 之后的查询串，只保留路径参与匹配。
- **Ant 风格路径匹配**：声明式路径里的占位符可直接命中真实 URL —— `/product/{productId}` 匹配 `/product/42`；
  `*` 匹配单段内任意字符，`**` 跨段匹配，还支持 `{name:[a-z-]+}` 这种内嵌正则（由内置的 `AntPathMatcher` 提供）。
- **模糊匹配**：同时使用 IDE 的 `MinusculeMatcher` 做大小写不敏感的子串/缩写匹配，输入 `prodlist` 也能找到 `/product/list`。
- **HTTP 方法过滤**：搜索框上方的 `All Methods` 下拉可切换成只看某一个方法（GET / POST / …），选择按项目记住；2022.3 起选中某个方法时下拉会变成强调色。
  平台自带的漏斗过滤器在本插件里从未生效（它的 action 每次都被 ActionManager 以"上下文组件未显示"拒绝），
  因此换成这个下拉，并删掉了配套的 `ChooseByNameFilter` 与 `GotoRequestMappingConfiguration`。
- **模块范围**：搜索框上方的 `All Modules` 下拉可把搜索限定到单个模块，选择按项目记住，下次打开仍生效。
  模块少于两个时不显示该下拉。原先的 `Only This Module` 复选框已移除（它取的是编辑器当前文件所属模块，
  从快捷键打开时经常为空或落在聚合模块上，导致勾选后直接"无结果"）。
- **图钉按钮（Show All in View）已隐藏**：它的作用是把列表里的接口当作 target 打开 Usage View（去找这些 Controller 方法的调用点），
  对"按 URL 跳到定义"这个场景没有意义。平台以 find-usages 标题是否为空决定这个按钮的可见性，所以本插件打开弹窗时传 `null`，
  按钮不再出现在搜索框右侧。
- **工具栏布局（2022.3 起）**：标题简化为 `RESTful Toolkit`，筛选与搜索分开；结果保持紧凑单行，左侧的 HTTP 方法标签使用圆角底色和原生文字，选中后使用渐变背景，Controller 位于右侧，避免相同 `/{id}` 路径难以区分。
  标题旁显示已加载的接口数，路径匹配位置以强调色加粗，长路径折叠中部，悬停可查看完整路径和源码位置。底部显示选中接口的 `Controller#method` 和快捷键，历史键位读取 IDE 当前配置。2022.2 保留原生结果渲染。

#### 大项目的接口过滤与刷新

如需限制扫描范围，在 IDEA 打开的项目根目录手动创建 UTF-8 文件 `.restfultoolkit.properties`。不配置或所有规则留空时搜索全项目。

例如只扫描订单和库存模块，跳过测试源码模块及内部包：

```properties
modules.include=orders*,inventory*
modules.exclude=*.test,*-test,legacy-*
packages.include=com.example.orders,com/example/inventory
packages.exclude=com.example.orders.legacy,com.example.inventory.internal
```

- 四行可以按需单独使用。多项用英文逗号分隔，区分大小写。模块和包条件同时生效，同类规则中排除优先。
- 模块名取自 IDE 的模块下拉框，`*` 可匹配任意长度的字符。例如 `orders*` 同时匹配 `orders` 和 `orders.main`。模块规则会先缩小注解索引的查询范围。
- 包规则使用 Java / Kotlin 文件的 `package` 声明，支持点和正斜杠。规则覆盖该包及所有子包，`com.example.api` 不会匹配 `com.example.apis`。插件在展开 Controller 方法前过滤包。
- 保存配置后重新打开搜索，服务树点 **Refresh Services in Project**。被排除的模块不再出现在下拉列表中。若仍搜不到，先确认上次选择的模块和 HTTP 方法是否仍适用。
- 相同范围下重复搜索会复用路径表，项目代码、模块根、配置或索引状态变化后重新扫描。IDE 有未同步的编辑内容或正在索引时，弹窗会在同步或索引完成后重查当前输入。手动刷新也会清除搜索缓存。
- 完整路径排在模糊结果和路径变量匹配之前，避免被 IDEA 的首批结果上限截掉。相同路径的不同方法和 Controller 保留独立结果。

### 2. Services Tree 工具窗口

IDE 右侧新增 `RestfulToolkit` 工具窗口，展示当前项目过滤范围内的 REST 接口。

- **树结构**：`Endpoints` 根节点和各模块显示接口数，接口行使用与搜索弹窗一致的 HTTP 方法标签和 URL，叶子节点 tooltip 显示 `Class#method`。
- **扫描在后台线程执行**（`ReadAction.nonBlocking` + Smart Mode），不会阻塞 EDT；节点采用 `AsyncTreeModel` 懒加载。
- **工具栏**：`Refresh Services in Project`、`Go to Service`。
- **交互**：单击选中并在下方展示详情；双击/回车跳转到源码；右键菜单提供 `Copy Full Url`（多选时以空行分隔）和 `Jump to Source`。
- **自动刷新**：工具窗口从隐藏状态重新可见时会重新扫描；选中项对应的 PSI 元素已失效时也会自动重建树。
- **上下分栏**：上半部分是服务树，下半部分是请求详情面板（可编辑 HTTP 方法、URL、参数、请求体、响应）。

### 3. 内置 HTTP 请求工具

在工具窗口里选中一个接口，直接在详情面板发起请求：

- 支持 `GET / POST / PUT / DELETE / HEAD / OPTIONS / TRACE / PATCH`。
- `Params`（参数）中的参数会替换 URL 中的 `{pathVar}` 占位符，剩余参数自动拼接为查询串。
- `Body`（请求体）页签非空时以 `Content-Type: application/json; charset=utf-8` 发送。
- **中文不乱码**：响应体按 `byte[]` 读取，再从 `Content-Type` 解析字符集（容错处理 `charset=`/`chars=`），解析不到或声明非法时回退 UTF-8。
- **非 JSON 响应原样展示**：合法 JSON 会美化缩进，HTML/纯文本/错误页保留原始内容；空响应显示 `200 GET (empty response)`。
- 超时保护：连接 5s、单请求 30s，请求期间不阻塞界面且可取消。
- 双击任一文本面板可复制其全部内容；`Ctrl/Cmd + Enter` 格式化 JSON。

### 4. Controller 方法上的复制生成动作

光标位于 Spring / JAX-RS 接口方法内时，编辑器右键菜单 ▸ `RestfulToolkit` 子菜单（或 `Alt + Shift + R`）提供四个动作，执行后写入剪贴板并弹出提示。

假设存在下面这个方法：

```java
@RestController
@RequestMapping("/product")
public class ProductController {

    @GetMapping({"/list", "/query"})
    public Product list(@RequestParam Integer id,
                        @RequestParam String name,
                        @RequestBody ProductForm form) { ... }
}
```

| 动作 | 输出内容 |
| --- | --- |
| **Generate && Copy Full URL** | `http://localhost:8080/product/list?id=1&name=demoData` —— 带 host:port + 上下文路径的绝对地址 |
| **Generate && Copy Relation URL** | `/product/list?id=1&name=demoData` 与 `/product/query?id=1&name=demoData`，**多路径按行分隔全部输出**（去重） |
| **Generate && Copy RequestBody (JSON)** | 由 `@RequestBody` 参数类型生成的 JSON 串（美化缩进）；方法没有该参数时提示"该方法没有 @RequestBody 参数" |
| **Generate && Copy Query Param (Key Value)** | `id=1&name=demoData&ok=true&date=2026-10-14 10:32:11` |

关于**多路径映射**：`@RequestMapping({"/a", "/b"})`、类级路径 × 方法级的组合都会展开；`Full URL` 只取第一条路径，`Relation URL` 会把所有组合逐行列出，便于一次复制多个环境的地址。
`@RequestMapping(params = "source=web")` 这类条件参数也会拼接成查询串出现在生成结果里。

识别到的方法参数注解为 `@PathVariable`、`@RequestParam`、`@RequestBody`；未标注解的参数按参数名纳入；
`HttpServletRequest / HttpServletResponse / HttpSession`（javax 与 jakarta 两种包名）会被自动跳过。

### 5. 实体类转换与 JSON 格式化

- **Convert to JSON**：在类文件里直接生成该 POJO 的 JSON 结构，用于快速构造测试数据。字段取值规则：
  - 基础类型/包装类/String/`BigDecimal` → 类型默认值，字符串为 `demoData`；
  - `Date` / `LocalDateTime` → 当前时间，格式 `yyyy-MM-dd HH:mm:ss`；
  - 枚举 → 第一个常量；数组 → 含一个元素的数组；
  - `List<T>` 泛型已完善：`List<String>` 生成 `["demoData"]`，`List<Entity>` 生成对应对象；
  - **自关联类型**只再展开一层即停止，不会无限递归或栈溢出。
- **Convert to JSON (Compressed)**：同上，输出单行紧凑 JSON。
- **Convert to Bulk Value**：按 `field: 默认值` 逐行输出（CRLF 分隔），会遍历整条父类链并跳过 `serialVersionUID`，适合填批量插入语句或造数脚本。
- Java 类与 Kotlin 类（`KtClassOrObject`）都支持。

## 框架与语言支持

| 体系 | 已支持的注解 |
| --- | --- |
| Spring MVC / Boot | `@Controller`、`@RestController`；`@RequestMapping`、`@GetMapping`、`@PostMapping`、`@PutMapping`、`@DeleteMapping`、`@PatchMapping` |
| JAX-RS | `javax.ws.rs.Path` 及 `@GET` / `@POST` / `@PUT` / `@DELETE` / `@HEAD` / `@PATCH` |
| 语言 | Java、Kotlin（Kotlin 控制器的 `arrayOf(...)`、`[...]` 多路径注解同样可解析） |

类级 `@RequestMapping` 作为基础路径参与拼接，且会沿父类链继承；无类级注解时按 `/` 处理，路径重复斜杠会被规范化。

## 端口与上下文路径

生成完整 URL 时的 host 前缀来自项目配置文件，规则如下：

- **读取项**：仅 `server.port` 与 `server.context-path`，缺省回退 `http://localhost:8080`。
- **扫描范围**：当前模块内名为 `application` / `bootstrap` 的 `.properties` / `.yml` / `.yaml`，
  优先级 `application.properties > application.yml > application.yaml > bootstrap.*`。
- **Profile 回落**：先读 `spring.profiles.active` 指向的 `application-<profile>.<ext>`，该文件中缺失的键回落到基础配置。
- **占位符**：`${VAR:default}` 取 `default` 值。
- **YAML 多文档**：支持 `---` 分段，逐段解析并展平为点号键（列表展平为 `[i]`），**后面的文档覆盖前面的**；单段解析失败只告警，不影响其余分段。
- 解析结果按文件缓存，不会在每次生成 URL 时重复读盘。

## 已知限制

以下行为是当前实现的边界，使用时请注意：

- 仅读取 `server.port` / `server.context-path`，**不识别** `server.servlet.context-path` 和 `server.address`（Spring Boot 2 以上的常见写法），需要时请自行改用旧键名。
- 不识别 `@RequestHeader`、`@MatrixVariable` 及 JAX-RS 的 `@QueryParam`，这些参数不会进入生成结果。
- 请求工具**没有自定义 Header 编辑界面**，只能改方法、URL、参数和 JSON 请求体。
- JAX-RS 仅覆盖 `javax.ws.rs`，`jakarta.ws.rs` 注解暂时无法识别。
- POJO 转 JSON 时 `List<实体>` 输出的是单个对象而非长度为 1 的数组（`@RequestBody List<X>` 参数则正确输出数组）；多层嵌套泛型未处理。
- Ant 风格匹配只用于"按 URL 导航"方向，生成的 URL 不做反向通配。
- YAML 多文档中的 `spring.config.activate.on-profile` 条件选择器不参与判断。
- 相比上游，本分支**移除了** JSON→POJO 反向生成、Live Template、Spring Boot 代码生成器、Kotlin 类转 JSON 独立动作等模块，聚焦在路由解析与 URL 生成主链路上。

## 与上游的差异

- 迁移到 IntelliJ Platform Gradle Plugin 2.x + Gradle 9 + JDK 21 构建工具链，以 Java 17 字节码兼容 IDEA 2022.2 起的运行环境；搜索窗口按 build 基线（223）分流。
- 组件注册改为 `@Service` 注解与 `projectService`，替换已弃用的 `project-components` / `application-components`。
- 服务树扫描从 EDT 移到后台 ReadAction；修复 Spring / Kotlin 解析过程中的 `ClassCastException`、`IndexOutOfBoundsException`、NPE。
- 补齐并修复 Kotlin Spring 路由解析，兼容新版 Kotlin PSI API。
- 支持一个映射注解声明多路径的 URL 生成与逐行复制。
- 修复 `@RequestMapping(params = ...)` 条件参数未参与 URL 生成的问题。
- 响应改为按字节读取并解析字符集，修复中文乱码；非 JSON 响应内容不再被丢弃。
- YAML 配置读取支持 `---` 多文档分段。
- 完善 `List` 泛型对象解析，补齐请求体 JSON 组装逻辑。
- HTTP 请求增加连接/读取超时；请求参数面板适配深色主题。

## 本地开发与构建

```bash
# 环境要求：JDK 21（本机路径不要写死到构建脚本里）
./gradlew runIde        # 启动沙箱 IDE 调试插件
./gradlew test          # 运行单元测试
./gradlew buildPlugin   # 打包 zip 到 build/distributions/
./gradlew verifyPlugin  # 检查插件的二进制兼容性
```

单元测试覆盖 Ant 路径匹配、`RequestPath` 路径拼接、URL 输入清洗、模块及包规则、同路径分组、精确命中优先、搜索取消，以及搜索框大字号筛选和窄窗口长路径渲染。

```
src/test/java/com/zhaow/restful/common/EndpointFilterTest
src/test/java/com/zhaow/restful/common/EndpointRoutesTest
src/test/java/com/zhaow/restful/common/spring/AntPathMatcherTest
src/test/java/com/zhaow/restful/method/RequestPathTest
src/test/java/com/zhaow/utils/ToolkitUtilTest
src/test/java/com/zhaow/restful/navigation/action/RestSearchUiTest
```

首次构建会下载 IntelliJ IDEA 发行版到 `.intellijPlatform/`，体积较大；本地机器相关的 IDE/JDK 路径配置放在 `local.properties`，已被 git 忽略，不要提交。

编译 SDK 为 2025.1，`--release 17` 限制 JDK API 与字节码版本；旧平台 API 兼容性还必须通过 Plugin Verifier 检查，不能仅凭 `sinceBuild` 判断。
`verifyPlugin` 默认检查 2022.3.3 和 2025.1；可通过 `-PcompatibilityIdePaths="<IDE目录1>;<IDE目录2>"` 使用已经解压的本地 IDE，避免重复下载。此入口的 IDE 解析器要求 build 223 起。

2022.2 的二进制兼容检查使用 [JetBrains 官方独立 Plugin Verifier](https://github.com/JetBrains/intellij-plugin-verifier)，下载其 `verifier-cli-<version>-all.jar` 并解压 IDEA 2022.2.5 后运行：

```bash
java -jar <verifier-all.jar> check-plugin build/distributions/RestfulToolkit-air-1.1.0.zip <IDEA-2022.2.5目录> -verification-reports-dir build/reports/legacyPluginVerifier
```

发布前请在最低支持版本及目标版本上检查二进制兼容性。测试报告位于 `build/reports/tests/test/index.html`。

UI 回归检查：在 2022.2 验证旧布局；在 2022.3+ 的 New UI 与 Classic UI 下（两者走同一套布局）检查模块与 HTTP 筛选、搜索历史、同路径不同 Controller、方向键 / 回车跳转，以及浅色 / 深色和缩放。

## 项目结构

```
src/main/java/com/zhaow/
├── restful/
│   ├── action/           # 实体类转 JSON / 压缩 JSON / Bulk Value
│   ├── annotations/      # Spring、JAX-RS 注解常量定义
│   ├── common/
│   │   ├── jaxrs/        # JAX-RS 注解解析
│   │   ├── resolver/     # 服务解析器（SpringResolver / JaxrsResolver）
│   │   └── spring/       # @RequestMapping 解析、AntPathMatcher
│   ├── method/           # URL/参数模型与四个"复制生成"动作
│   ├── navigation/       # Go to Service 导航与过滤
│   ├── navigator/        # Services Tree 工具窗口与请求面板
│   └── popup/action/     # Alt+Shift+R 快捷动作面板
└── utils/                # JSON、资源 bundle、URL 工具
src/main/resources/META-INF/plugin.xml   # 扩展点、动作与快捷键注册
```

## 许可证与致谢

本项目基于 [Apache-2.0 LICENSE](LICENSE) 发布，沿用上游 [RestfulToolkit](https://github.com/mrmanzhaow/RestfulToolkit)
（作者 [mrmanzhaow](https://github.com/mrmanzhaow)）的代码与授权条款，并经其修复分支 RestfulToolkit-fix 演进而来。

按 Apache-2.0 的要求，第三方来源文件的版权声明与作者署名**全部原样保留**，未被改写或删除：

| 文件 | 来源 | 保留内容 |
| --- | --- | --- |
| `restful/common/spring/AntPathMatcher.java` | Spring Framework | `Copyright 2002-2017 the original author or authors` + Apache 2.0 头 + `@author` 列表（Arendsen / Hoeller / Harrop / Poutsma / Stoyanchev / Brannen） |
| `restful/common/spring/StringUtils.java` | Spring Framework | 同上 |
| `restful/navigation/action/RestServiceChooseByNamePopup.java`、`restful/navigator/RestServiceProjectsManager.java` | JetBrains s.r.o. | `Copyright 2000-2017 JetBrains s.r.o.` + Apache 2.0 头 |

源码 Java 包名沿用上游的 `com.zhaow.*`，未做重命名（重命名会破坏与上游的对照，也与上述署名无关）。
`plugin.xml` 中的 `<vendor>` 已改为本项目维护者信息，因为 Marketplace 的发布者必须与实际上传账号一致；
上游的 `<change-notes>` 版本历史（1.0.3 ~ 2.1.6）原文存档在下方「上游版本历史」，市场页面的更新说明精简为本分支条目加署名链接；本分支的改动从 1.0.0 起单独记账（独立版本线，见「版本号规则」）。

## 上游版本历史（原文保留）

以下为上游 RestfulToolkit（作者 mrmanzhaow）及 RestfulToolkit-fix 的原始更新记录（1.0.3 ~ 2.1.6），原文保留不做改写：

- 2.1.6 Stability and performance pass:
  the Services tree scan now runs on a background read action instead of blocking the EDT;
  fixed ClassCastException / IndexOutOfBoundsException / NPE crashes in the Spring and Kotlin resolvers;
  HTTP requests now have connect and read timeouts;
  "Convert to JSON" no longer degrades after a self-referential class is converted;
  server.port / context-path lookup now reads application.yaml and falls through profiles correctly.
- 2.0.8 修复2022.3版本报错问题；黑色主题下请求参数的面板也改为黑色
- 2.0.7 Bug fixed
- 2.0.6 Bug fixed, add Copy Query Param (Key Value)
- 2.0.5 Bug fixed, supported http request OPTIONS,TRACE,CONNECT methods.
- 2.0.4 Fixed NullPointerException with Kotlin project.
  Fixed IllegalArgumentException: No enum constant com.zhaow.restful.method.HttpMethod.HEAD
  Supported Kotlin 1.2 level.
- 2.0.3 Improvements in navigate service(url), auto pasted copied http url to from clipboard. Bug fixed.
- 2.0.2 Match mapped URLs for Controllers without @RequestMapping annotations;
  Supported mapped URLs for Controllers extended supper Object with @RequestMapping annotations.
  Added Popup Menus ( "Copy Full Url", "Jump to Source") for service nodes.
- 2.0.1 Fixed JSON generation issue with POJO contains array fields;
- 2.0 Add Kotlin language supported; Fixed some bugs.
- 1.1 Supported JAX-RS; Format JSON data , use "Command + Enter" on Mac
  (增强 POJO 生成 json 功能,处理 List、Enum等类型，处理自关联场景); Fixed some bugs.
- 1.0.9 Service url navigation: matched restful style request mappings (e.g.:"/product/{productId}");
- 1.0.8 Bug fixed
- 1.0.7 Match more mapped URLs ; (识别更多映射) Replaced icons; Add "Convert to JSON (Compressed)" function to java class;
- 1.0.6 Compatible with IDEA 2016 (兼容 IDEA 2016)
- 1.0.5 修复发送请求IDE卡死的问题.
- 1.0.4 Format Date type (格式化 Date 类型)
- 1.0.3 Small cleanup some code.
