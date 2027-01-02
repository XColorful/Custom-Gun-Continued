> #120 提示词

# 

```
现在需要排查一个历史遗留的bug：

触发方式：
- 原因不明，无已知可复现方式
- 当连接到主机/服务器时，可能会出现第一次连不上，取消连接或超时后主机/服务端日志会有显示断开连接，但是第二次一般就连上，连接速度正常
- CGC/TaCZ1.1.8/TaCZ1.2.0均有可能触发

TaCZ1.2.0更新了枪包分片传输，但是仍然触发，因此不再参考现成实现，当作一个完全全新的故障来排查

需要：
- 在主机/服务端、客户端侧进行连接的相关节点都加日志
- 需要包含相关信息，以便触发该问题时可排查在哪一步卡住

在当前工作区可以添加任意mixin，直到排出该问题前都不算正式引入
```

# 

我先摸清项目结构，以及与连接、网络同步相关的代码节点。

已定位到连接链路的关键节点：Forge 登录握手（`HandshakeHandler`/`LoginWrapper` + CGC 的 `S2CMessageSyncedEntityDataMapping`）、客户端登录/进世界阶段、服务端 `ServerLoginPacketListenerImpl`/`PlaceNewPlayer`，以及 CGC 的 `S2CMessageSyncDataPack` 同步。下面开始加入临时诊断日志与一个连接卡住看门狗（15 秒无进展会打印相关线程堆栈）。

核心日志和 mixin 已接入，现在编译验证（同时确认 refmap/混入签名无误）。

编译已通过。接下来临时启动一次专用服务端，验证服务端侧 mixin 能正常应用且无注入错误（运行目录 `run/` 已被 gitignore）。

已完成客户端/服务端连接链路的临时诊断埋点，编译通过（`:forge-compat:compileJava`），未提交。

## 日志约定

所有诊断日志统一带 `[CGC-CONN]` 前缀，直接 grep 即可。每行包含：

`stage=... conn=#序号 remote=地址 player=名字 thread=线程名 t=毫秒时间戳 age_ms=连接耗时 since_ms=距上次日志`

阶段日志分为 `ENTER` / `INFO` / `DONE`（带 `elapsed_ms`）/ `ERROR` / `CLOSE`。

## 新增内容

- 诊断工具与看门狗：[ConnectionDiag.java](core/src/main/java/dev/xcolorful/customgun/core/network/ConnectionDiag.java)
    - 每个连接跟踪当前活跃阶段；**超过 15 秒无进展**输出 `WATCHDOG`，并打印当前阶段线程、`Render thread` / `Server thread` / `main` 以及 Netty 线程的堆栈。
- CGC 自身路径（直接加日志）：
    - 握手指令：[S2CMessageSyncedEntityDataMapping.java](core/src/main/java/dev/xcolorful/customgun/core/network/message/handshake/S2CMessageSyncedEntityDataMapping.java)、[C2SMessageAcknowledge.java](core/src/main/java/dev/xcolorful/customgun/core/network/message/handshake/C2SMessageAcknowledge.java)
    - 数据包同步：[S2CMessageSyncDataPack.java](core/src/main/java/dev/xcolorful/customgun/core/network/message/resource/S2CMessageSyncDataPack.java)、[_S2CMessageSyncDataPack.java](core/src/main/java/dev/xcolorful/customgun/client/network/message/resource/_S2CMessageSyncDataPack.java)、[_AllDataManager.java](core/src/main/java/dev/xcolorful/customgun/core/resource/_AllDataManager.java)
    - 发送与登录事件：[ForgeNetworkAdapter.java](forge-compat/src/main/java/dev/xcolorful/customgun/forge/network/ForgeNetworkAdapter.java)、[ForgeClientModEvent.java](forge-compat/src/main/java/dev/xcolorful/customgun/forgeclient/init/ForgeClientModEvent.java)
- 服务端/客户端 Mixin（均在 `forge-compat/.../mixin/network/` 与 `forgeclient/mixin/network/`，并已注册进两份 mixins.json）：
    - 连接生命周期：`Connection`（打开/关闭、setListener、压缩、异常、断开）
    - Forge 登录握手：`HandshakeHandler`（握手包顺序、每 tick 发送/等待、`sentMessages` 快照、回复处理、注册表注入、配置同步）、`LoginWrapper`（loginwrapper 收发）、`NetworkRegistry`（gatherLoginPayloads 顺序）、`NetworkInstance`（**捕获 Forge 原本静默吞掉的事件异常**，以及早期事件分发/handled 结果）、`ConfigSync`
    - 服务端：`ServerHandshakePacketListenerImpl`、`ServerLoginPacketListenerImpl`、`ServerGamePacketListenerImpl`、`PlayerList`
    - 客户端：`ConnectScreen`（连接状态文案）、`ClientHandshakePacketListenerImpl`（hello/压缩/custom query/GameProfile）、`ClientPacketListener`（PLAY 登录、spawn、配方/tags、custom payload、断开）、`ReceivingLevelScreen`（Loading terrain 开始/结束与是否 30s 超时）

## 测试与取日志

在 IDEA 里分别启动客户端和服务端，复现“第一次连不上、取消或超时”后，把两侧的 `logs/latest.log`（或 `debug.log`）发我，重点搜 `[CGC-CONN]`：

- 若出现 `WATCHDOG`，它直接标出卡在哪一步以及各线程调用栈；
- 若服务端停在 `HANDSHAKE_WAIT_REPLIES` 且 `sent` 长期不清空，重点看 `HANDSHAKE_REPLY_RECEIVED/PROCESSED` 与 `LOGIN_CUSTOM_QUERY_REPLY_RESULT`；
- 若客户端停在 `CLIENT_LOGIN_CUSTOM_QUERY_RECEIVED` / `CLIENT_HANDSHAKE_S2C_*`，看是否为握手包网络线程被主线程阻塞；
- 若停在 `CLIENT_RECEIVING_LEVEL_SCREEN_OPEN` 或 `CLIENT_SYNC_DATAPACK_*`，看是否 `Loading terrain` / 枪包同步/资源重载卡住。

说明：`runServer` 因 `:core:compileJava` 无法解析 `forge:1.20.1-47.4.23_mapped_official_1.20.1` 依赖未能实际启动，运行期 mixin 应用尚未验证；Vanilla 目标已被 Mixin AP 成功映射进 refmap，Forge 目标已逐个人工核对签名。排查结束后这些日志与 mixin 可整体移除。

# 

```
日志见D:\Temp-File\

刚才的测试方式：
- 两台机子都删掉游戏目录下usercache.json、usernamecache.json、servers.dat、servers.dat_old，然后启动
- 主机新建世界，开局域网
- 客户端连接，首次失败，第二次成功
- 重新启动，客户端第一次连接成功
- 再次删除游戏目录下几个文件，然后启动
- 同一存档，连续失败两次，第三次成功
```

# 

我先读取 `D:\Temp-File\` 下的日志，对比失败连接与成功连接的 `[CGC-CONN]` 阶段序列。

分析日志后发现，失败的连接都卡在同一位置：服务端记录了 `SERVER_LOGIN_HELLO`，客户端却没有收到 `ClientboundHelloPacket`，之后两端各自等待到 30 秒超时。为区分是服务端没有发出回复包，还是客户端没有收到或没有解码，我会在握手包发送和接收路径以及登录状态上补充诊断，然后再麻烦你复现一次。

从三组日志看，失败连接的表现完全一致：

- 客户端已把 `ClientIntentionPacket` 和 `ServerboundHelloPacket` 发给服务端。
- 服务端已进入 `ServerLoginPacketListenerImpl.handleHello`，也创建了 `HandshakeHandler`，共 27 个消息；但之后一直停在登录 tick，既没有记录 `SERVER_LOGIN_KEY_AUTHENTICATING`，也没有任何 `HANDSHAKE_TICK_SEND`。
- 客户端从 `NETTY_CHANNEL_ACTIVE` 之后没有收到任何登录包，30 秒后触发 `ReadTimeoutException`；两端都没有异常堆栈，看门狗里 Netty 线程也只是空闲等待。
- 成功连接则会在 `handleHello` 后约 600ms 收到客户端的 key 包并进入认证。

也就是说，失败点在服务端处理 `handleHello` 到客户端收到 `ClientboundHelloPacket` 这一段，尚未进入 Forge 握手和枪包同步。现有日志还不足以区分两种情况：服务端没有发出包，或者发出后客户端未收到/未解码。

已补充以下临时诊断并编译通过：
- 服务端 `handleHello` 的返回、`Connection.send(ClientboundHelloPacket)` 的调用与返回。
- `tick` 中 `NetworkHooks.tickNegotiation` 的调用与返回。
- 连接层 `sendPacket` / `doSendPacket` / `writeAndFlush` future 结果 / `channelRead0` 入站包，`channelActive` 附带 `autoRead` 状态。

另外注意到一处版本差异：主机日志是 Forge 47.4.23，客户端日志是 Forge 47.4.16（双方启动目录相同）。如果这不是有意配置，测试时可以顺手统一。

改动尚未提交。用新构建重新复现后，把新的主机和客户端日志放到 `D:\Temp-File\` 即可。

# 

```
多次重启重试都无法复现，之前的测试方式并不能总是复现
就之前排查到的卡住的位置是否能排查出可能的问题？
- 是否可能是usercache相关首次访问/本身受网络影响？
- 没发送hello包是否是模组mixin问题？

客户端模组和成功的日志放在D:\Temp-File\了
```

# 

我先看一下 `D:\Temp-File\` 里新增的客户端模组列表和成功日志，再结合服务端 `handleHello` 的实现，分析 usercache 和 mixin 这两个可能。

结合之前三组失败日志和新日志（`debug-host/client (4).log`），结论如下。

### 1. usercache 首次访问 / 网络影响：基本可以排除

- `usercache.json` 由 `Services.java` 在服务端启动时交给 `GameProfileCache`；登录握手阶段 `ServerLoginPacketListenerImpl.handleHello` 完全不访问它。它只在：
  - 世界加载阶段 `OldUsersConverter`（开局域网之前）；
  - `PlayerList.placeNewPlayer`（认证和 Forge 握手都完成、玩家真正进世界时）。
- `usernamecache.json` 是 Forge 的 `UsernameCache`：`MinecraftForge` 构造时加载，玩家登录/登出事件时写入（`ForgeInternalHandler`），同样不在 hello 路径上。
- `servers.dat` / `servers.dat_old` 只影响客户端服务器列表和服务器地址显示。
- Mojang 会话认证（客户端 `joinServer`、服务端 `hasJoinedServer`）发生在客户端**收到 `ClientboundHelloPacket` 并回复 `ServerboundKeyPacket` 之后**。失败日志里客户端没有 `CLIENT_LOGIN_HELLO_RECEIVED`，服务端没有 `SERVER_LOGIN_KEY_AUTHENTICATING`，说明认证网络阶段根本还没开始。
- 另外旧失败日志和新成功日志的整包连接启动约 5 秒、状态查询和登录同时发起等时序一致；失败与成功使用的是同一个 `handleHello` 分支（`XColorful` 在局域网集成服务端上走正版认证分支 KEY，成功连接日志也出现了 `SERVER_LOGIN_KEY_AUTHENTICATING`）。

所以 usercache 首次访问或认证服务网络慢，解释不了这次卡点；删除那些文件更像是触发“重启后首次连接”时序的操作，不是原因本身。

### 2. 是否是模组 mixin 问题：目前证据不支持

- 扫描了 `D:\Temp-File\mods` 下全部模组 jar：
  - 除 customgun / cgctactical 外，没有任何模组引用或 mixin `ServerLoginPacketListenerImpl`、`ClientHandshakePacketListenerImpl`、`ClientboundHelloPacket`、`Connection`、`PacketEncoder/PacketDecoder`、`NetworkFilters` 等登录链路类。
  - cgctactical 的 mixin 都在实体/物品/爆炸侧；customgun 原有正式 mixin 只有 `ServerGamePacketListenerImplMixin`（PLAY 阶段）。
  - 当前登录相关 mixin 都是这次排障临时加的诊断 mixin，只打日志，没有 `cancellable` 或改写返回值；而且该 bug 在加诊断前、CGC/TaCZ 1.1.8/1.2.0 时期就已存在。
- 如果当时 `handleHello` 里发生异常（包括被 mixin 影响），旧构建里已有的 `ConnectionMixin.exceptionCaught` 会记录 `NETTY_EXCEPTION_CAUGHT`；失败日志中没有。因此也可以排除客户端/服务端在 hello 处理阶段抛异常。

### 3. 卡住位置本身还能推断出什么

失败日志中服务端记录了 `SERVER_LOGIN_HELLO`，随后 30 秒只有 `SERVER_LOGIN_TICK`，没有握手 tick，也没有异常；Netty 线程在 30 秒节点时都处于空闲 selector 等待。按 `handleHello` 源码，正版分支会在 Netty 线程里同步调用 `connection.send(ClientboundHelloPacket)`，否则就会走 NEGOTIATING 分支并出现 `HANDSHAKE_TICK_SEND`。因此最可能的情况是：

- 服务端已把 `ClientboundHelloPacket` 写入 Netty/TCP；
- 但客户端始终没有把它解码到 `ClientHandshakePacketListenerImpl.handleHello`（30 秒内零入站包，随后 `ReadTimeoutException`）。

不过旧日志缺少发包/收包标记，不能 100% 证实是“服务端写了但客户端没收到/没读”，还是“服务端在写之前被什么拦住了”。新构建里已经加了：

- 服务端：`SERVER_LOGIN_SEND_HELLO_CALL`、`OUTBOUND_SEND_PACKET`、`OUTBOUND_WRITE_PACKET`、`OUTBOUND_WRITE_SUBMITTED`/`OUTBOUND_WRITE_OK`/`OUTBOUND_WRITE_FAILED`；
- 服务端分支：`SERVER_LOGIN_TICK_NEGOTIATION_CALL`（若进入 NEGOTIATING 分支）；
- 客户端：`INBOUND_PACKET packet=ClientboundHelloPacket`（解码后、调用 listener 前）以及 `CLIENT_LOGIN_HELLO_RECEIVED`。

下次复现时可直接判定：
- 服务端有 `SERVER_LOGIN_SEND_HELLO_CALL` + `OUTBOUND_WRITE_OK`，客户端无 `INBOUND_PACKET`：问题在 TCP/内核/防火墙或客户端 Netty 读取/autoRead 层；
- 客户端有 `INBOUND_PACKET` 但无 `CLIENT_LOGIN_HELLO_RECEIVED`：问题在客户端 listener/处理层；
- 服务端无 `SERVER_LOGIN_SEND_HELLO_CALL` 但出现 `SERVER_LOGIN_TICK_NEGOTIATION_CALL`：走进了 NEGOTIATING 分支；
- 服务端两个都没有：`handleHello` 中途被阻塞或异常（新日志会一起看到）。

另外两次日志里主机 Forge 是 **47.4.23**，客户端是 **47.4.16**，版本并不一致。虽然它不像这次卡点的直接原因，但作为控制变量，建议后续测试把两端 Forge 版本统一后再观察。
