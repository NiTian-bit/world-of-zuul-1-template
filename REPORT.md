# 软件工程实训任务一：代码规范与标注

## 1. 样例工程的结构

World of Zuul 是一个 Java 文本冒险游戏。原版地图有大学正门外、阶梯教室、校园酒吧、计算机实验室和行政办公室五处地点，玩家从正门外出发，通过命令在相连的房间间移动。

| 类 | 原版职责 |
| --- | --- |
| Main | 创建 Game 并调用 play 启动游戏。 |
| Game | 建立地图、保存当前位置、运行主循环并分派命令。 |
| Parser | 读取一行输入，提取命令词和可选的第二个词。 |
| CommandWords | 保存合法命令词，并供帮助信息列出这些命令。 |
| Command | 保存解析结果，包括命令词及可选参数。 |
| Room | 保存房间描述和方向出口；每个出口指向另一个房间。 |

### 原版 UML 类图

![原版 World of Zuul UML 类图截图](docs/original-class-diagram.png)

另附[可编辑的 Draw.io 类图](docs/软件工程实践类图.drawio)，保留提交时提供的原图。改进后的 Mermaid 简图包含新增的数据库类。

#### 原版 UML 类图（简图）

~~~mermaid
classDiagram
    Main ..> Game : 创建并启动
    Game --> Parser : 读取命令
    Game ..> Command : 分派
    Game --> Room : 当前位置
    Parser --> CommandWords : 验证命令词
    Parser ..> Command : 创建
    Room --> Room : 方向出口
~~~

以从起点输入 go east 为例，Parser 将它拆成 go 和 east，先用 CommandWords 检查 go，再生成 Command。Game 的 processCommand 选中移动分支，查询当前房间的 east 出口，最后把当前位置更新为阶梯教室。没有对应出口时，当前位置保持不变。

### 原版编译与运行复验

将个人 Fork 克隆到本地后，用 git remote -v 核对 origin。为避免切换正在开发的分支，可从原版提交 9c68839 单独导出源码。在仓库根目录用 PowerShell 执行：

~~~powershell
$original = New-Item -ItemType Directory (Join-Path $env:TEMP ('zuul-original-' + [guid]::NewGuid()))
git archive --output="$original/source.zip" 9c68839 src
Expand-Archive "$original/source.zip" "$original/source"
$files = Get-ChildItem "$original/source/src" -Recurse -Filter *.java | Select-Object -ExpandProperty FullName
javac --release 11 -encoding UTF-8 -d "$original/classes" $files
java -cp "$original/classes" cn.edu.whut.sept.zuul.Main
~~~

依次输入 help、go east、go up、quit now、quit。原版依次列出 go、quit、help，进入阶梯教室，提示没有出口，拒绝带参数的退出，最后正常退出。

## 2. 代码标注与命令分派改进

原有包、类和方法注释保留并按现有行为校正，新加的类和方法补充了 Javadoc。例如，Room.getExit 的返回说明指出不存在出口时返回 null；Game 的移动和回退方法说明了什么时候写入或取出历史；TeleportRoom 说明了候选落点和每次进入重新抽取的规则。

原版命令名单在 CommandWords，处理逻辑却在 Game.processCommand 的连续条件分支里。新增命令时需要同时更新这两处，漏改其中一处就会出现命令可以识别却不能执行，或处理方法存在却无法从终端调用的情况。

现在 CommandWords 使用 LinkedHashMap 保存命令词和处理器。Game 初始化时为各命令注册对应的方法；processCommand 查到处理器后直接执行，没查到则提示未知命令。Parser 只负责拆分输入，help 从注册表读取命令名。处理器返回 true 时主循环结束；正常移动、查看和回退均返回 false。这样加入 look 和 back 时，不需要改动分派方法，也不需要另维护一份帮助名单。输入到达末尾时，主循环也能正常结束。

### 改进后 UML 类图（简图）

~~~mermaid
classDiagram
    Main ..> Game : 创建并启动
    Game --> Parser : 读取命令
    Game --> CommandWords : 注册与查找处理器
    Game --> GameStore : 存取进度和设置
    Game ..> Command : 分派
    Parser ..> Command : 创建
    CommandWords ..> Command : 处理器参数
    Game --> Room : 当前位置与历史
    Room --> Room : 方向出口
    Room --> "0..*" Item : 房间物品
    Room <|-- TeleportRoom
    TeleportRoom --> "1..*" Room : 候选落点
~~~

## 3. 功能扩充

1. **房间物品与 look。** Item 保存物品描述和以千克为单位的重量。Room 使用列表保存物品，没有预设数量上限；相同描述的物品也能同时存放。输入 look 后，依次显示当前位置、出口和物品明细；空房间会给出提示。实验室放置了备用键盘和网线，阶梯教室放置了讲义。
2. **单步回退。** 一次成功移动会把出发房间压入历史栈。输入一次 back，取出栈顶房间并回到那里，无须寻找反向出口。
3. **多级回退。** 连续输入 back 按相反顺序取出各次移动的出发房间。回退不会再次写入历史；无效方向、缺少移动参数和带参数的 back 也不会修改已有记录。历史耗尽后再次回退，会提示没有前一个房间。
4. **随机传送室。** 从行政办公室向北可以进入传送室。每次进入都会从正门外、阶梯教室、校园酒吧和计算机实验室中抽取一个落点。进入传送室并到达目的地算一次移动，因此从落点输入 back 会回到行政办公室。普通房间和传送室通过 Room.onEnter 实现不同的进入行为，移动命令统一调用这一方法。
5. **本地数据库（README 选项 8）。** GameStore 通过 JDBC 访问 SQLite。`game_save` 表保存当前位置的固定房间编号和按栈顶到栈底排列的历史；`user_settings` 表独立保存自动显示物品的开关。`save` 覆盖唯一存档，`load` 恢复位置和历史。读档前验证全部房间编号，避免部分恢复后破坏当前状态。`autoitems on` 和 `autoitems off` 立即保存设置，下次启动自动读取；直接输入 `autoitems` 可查询。退出不会自动存档，静态地图和默认物品仍由程序初始化。存档快照分别保存位置与历史；首次只读查询不创建文件，已有数据库使用只读连接，旧版表结构仍可直接读取。

## 4. 运行与测试结果

使用 JDK 11 或更高版本和 Maven，在仓库根目录执行：

~~~powershell
mvn clean test
mvn compile exec:java
~~~

使用 JDK 21 按 Java 11 目标进行干净构建，共运行 **18 项 JUnit 测试**：CommandWordsTest 2 项、GameTest 11 项、RoomTest 5 项，失败、错误和跳过均为 0。Maven 将结果写入 `target/surefire-reports/`。命令测试使用脚本化输入，传送测试控制随机下标或种子，数据库测试使用独立临时目录。

### 源码标注检查

在仓库根目录用 PowerShell 执行以下命令，分别检查 Java 11 兼容性、编译告警和 Javadoc 标注（含非公开成员）：

~~~powershell
$files = Get-ChildItem src -Recurse -Filter *.java | Select-Object -ExpandProperty FullName
javac --release 11 -encoding UTF-8 -Xlint:all -Werror -d target/strict-classes $files
javadoc -quiet -private -encoding UTF-8 -charset UTF-8 -docencoding UTF-8 -Xdoclint:all -Werror -d target/javadoc $files
~~~

两项检查均通过。生成的类文件和说明页面位于 target/，不纳入版本控制。

### 单元测试与功能回归用例

| 测试类 | 用例 | 验证点 |
| --- | --- | --- |
| [CommandWordsTest](test/cn/edu/whut/sept/zuul/CommandWordsTest.java) | `registeredCommandIsListedAndDispatchable` | 注册新命令后，帮助名单按注册顺序展示，查表可执行，未知命令无匹配。 |
| [CommandWordsTest](test/cn/edu/whut/sept/zuul/CommandWordsTest.java) | `duplicateRegistrationPreservesOriginalHandler` | 重复注册报错，原处理器仍保留。 |
| [GameTest](test/cn/edu/whut/sept/zuul/GameTest.java) | `dispatchesRegisteredCommandsAndPreservesOriginalBehavior` | 帮助、空输入、未知命令、正常移动、无效方向、缺少方向及退出逻辑回归。 |
| [GameTest](test/cn/edu/whut/sept/zuul/GameTest.java) | `exitsAtEndOfInput` | 输入流结束时正常退出。 |
| [GameTest](test/cn/edu/whut/sept/zuul/GameTest.java) | `lookShowsEmptyAndPopulatedRoomsWithoutMoving` | 显示空房间、出口及多件物品重量；拒绝带参数的 look，重复查看不移动。 |
| [RoomTest](test/cn/edu/whut/sept/zuul/RoomTest.java) | `keepsAllItemsWithoutExposingRoomInventory` | 验证重名物品、插入顺序及返回列表的不可修改性。 |
| [RoomTest](test/cn/edu/whut/sept/zuul/RoomTest.java) | `rejectsInvalidItems` | 拒绝空白描述、负重量和 NaN。 |
| [GameTest](test/cn/edu/whut/sept/zuul/GameTest.java) | `backRetracesSuccessfulMovesOnly` | 第一次 back 回到上一房间，连续 back 回到起点；失败移动和错误参数不改变历史。 |
| [GameTest](test/cn/edu/whut/sept/zuul/GameTest.java) | `backAfterTeleportReturnsToTheDepartureRoom` | 固定落点可复现；从落点回退至传送前的行政办公室。 |
| [RoomTest](test/cn/edu/whut/sept/zuul/RoomTest.java) | `teleportSelectsAgainOnEveryEntry` | 连续进入分别抽取候选；修改原列表不改变房间的落点配置。 |
| [RoomTest](test/cn/edu/whut/sept/zuul/RoomTest.java) | `teleportRequiresOrdinaryDestinations` | 拒绝空候选列表和另一个传送室。 |
| [RoomTest](test/cn/edu/whut/sept/zuul/RoomTest.java) | `teleportRejectsDuplicateDestinations` | 拒绝重复落点，避免同一房间获得额外抽签机会。 |
| [GameTest](test/cn/edu/whut/sept/zuul/GameTest.java) | `savesSecondTeleportLandingAndRestoresRouteWithoutDrawingAgain` | 连续传送后保存，跨会话恢复落点及回退路线；读档和回退不抽签。 |
| [GameTest](test/cn/edu/whut/sept/zuul/GameTest.java) | `restoresLatestSaveAndIndependentSettingAcrossSessions` | 覆盖单槽存档，跨会话恢复位置和历史；显示设置独立保存并影响房间输出。 |
| [GameTest](test/cn/edu/whut/sept/zuul/GameTest.java) | `missingOrIncompatibleSaveDoesNotReplacePosition` | 无存档时提示；存档含未知房间时保留当前位置和历史。 |
| [GameTest](test/cn/edu/whut/sept/zuul/GameTest.java) | `readOnlyCommandsDoNotCreateDatabase` | 查询默认设置或无档读档不创建数据库。 |
| [GameTest](test/cn/edu/whut/sept/zuul/GameTest.java) | `invalidPersistenceCommandsLeaveDatabaseUntouched` | 无效存档、读档和设置参数给出用法提示，不创建数据库。 |
| [GameTest](test/cn/edu/whut/sept/zuul/GameTest.java) | `restoresLegacyDatabaseWithRepeatedRooms` | 用旧表样例检查免迁移读档，保留重复房间及其回退顺序。 |

### 手动复验路线

启动后依次输入 `help`、`go south`、`look`、`go east`、`go north`、`save`、`quit`。在实验室能看到两件物品，从行政办公室进入传送室后保存的是实际落点。重启并输入 `load`，连续三次 `back` 应依次到达行政办公室、实验室、正门外；再回退一次应提示没有上一房间。落点可能随运行变化；读档应恢复保存时的那个落点。另可在首轮移动前输入 autoitems on，重启后输入 autoitems 应仍显示 on。若要观察初次读档提示，请在没有 zuul.db 的独立目录运行。

## 5. README 要求与交付对照

| 任务要求 | 仓库中的交付与验证 |
| --- | --- |
| Fork、克隆、运行原版、分析结构 | 已在个人 Fork 完成开发。第 1 节记录结构、类职责和原版移动流程，并提供截图、Draw.io 原图和 Mermaid 简图。 |
| 按 Javadoc 标注源码 | 提交 `44e334f` 补充样例注释，后续为新增类和方法补齐注释。`package-info.java` 说明包职责，类和方法注释说明参数、返回值及异常，关键代码片段解释回退和抽签规则。 |
| 分析并改善设计 | 第 2 节说明命令注册表如何统一查找、分派和帮助展示；第 3 节说明历史、传送与持久化的设计取舍。 |
| 选择功能并完整实现 | 已实现题目选项 1、2、3、4、8。其中 2 和 3 由同一个历史栈实现；其余选项属于可选示例。 |
| 编写并执行测试 | 第 4 节列出全部 18 项测试与对应验证点，并给出复验命令。 |
| 提交代码、UML 和报告 | 代码、测试和报告均纳入版本控制。`f6cdf1e` 扩充命令与房间交互，`a6f55cb` 改进 SQLite，`612b8e0` 改进随机传送。 |

课程模板版报告见 [软件工程实践报告（公开版）](docs/practice-report.docx)，其中保留原版运行、各项功能演示、测试结果和问题定位的截图。
