# GB28181 直播 Demo 说明

## 功能概述

本模块实现了基于 GB28181 协议的视频直播功能，包括 SIP 会话发起和 RTP 流传输。

## 文件结构

```
app/src/main/java/com/joeyzh/android/walletdemo/gb28181/
├── SipClient.kt              # SIP 客户端
├── RtpStreamHandler.kt       # RTP 流处理器
├── GB28181Activity.kt        # 直播界面
└── README.md                 # 本说明文档
```

## 直播会话流程

### 完整流程图

```
┌─────────────┐                    ┌─────────────┐                    ┌─────────────┐
│   客户端     │                    │  SIP 服务器   │                    │  设备/摄像机  │
│  (SIP UA)   │                    │  (SIP Server)│                    │  (IPC/NVR)  │
└──────┬──────┘                    └──────┬──────┘                    └──────┬──────┘
       │                                  │                                  │
       │  1. REGISTER 注册请求             │                                  │
       │─────────────────────────────────>│                                  │
       │                                  │                                  │
       │  2. 200 OK 注册成功               │                                  │
       │<─────────────────────────────────│                                  │
       │                                  │                                  │
       │  3. 心跳 NOTIFY (保活)            │                                  │
       │─────────────────────────────────>│                                  │
       │                                  │                                  │
       │  4. 200 OK                      │                                  │
       │<─────────────────────────────────│                                  │
       │                                  │                                  │
       │  5. INVITE 邀请 (含 SDP)         │                                  │
       │─────────────────────────────────>│                                  │
       │                                  │  6. INVITE 转发                  │
       │                                  │─────────────────────────────────>│
       │                                  │                                  │
       │                                  │  7. 200 OK (含 SDP 响应)          │
       │                                  │<─────────────────────────────────│
       │  8. 200 OK                      │                                  │
       │<─────────────────────────────────│                                  │
       │                                  │                                  │
       │  9. ACK 确认                    │                                  │
       │─────────────────────────────────>│                                  │
       │                                  │  10. ACK 转发                    │
       │                                  │─────────────────────────────────>│
       │                                  │                                  │
       │                                  │  11. RTP 流传输 (视频/音频)       │
       │                                  │<─────────────────────────────────│
       │<────────────────────────────────────────────────────────────────────│
       │                                  │                                  │
       │  12. BYE 结束会话                │                                  │
       │─────────────────────────────────>│                                  │
       │                                  │  13. BYE 转发                    │
       │                                  │─────────────────────────────────>│
       │                                  │                                  │
       │                                  │  14. 200 OK                     │
       │                                  │<─────────────────────────────────│
       │  15. 200 OK                     │                                  │
       │<─────────────────────────────────│                                  │
       │                                  │                                  │
```

## 详细步骤说明

### 步骤 1-2: SIP 注册

**客户端 → 服务器：REGISTER 请求**

```
REGISTER sip:192.168.1.100:5060 SIP/2.0
Via: SIP/2.0/UDP 192.168.1.100:5060;branch=z9hG4bK12345
From: <sip:34020000002000000001@192.168.1.100>;tag=abc123
To: <sip:34020000002000000001@192.168.1.100>
Call-ID: 12345@192.168.1.100
CSeq: 1 REGISTER
Contact: <sip:34020000002000000001@192.168.1.100:5060>
Expires: 3600
Content-Length: 0
```

**服务器 → 客户端：200 OK 响应**

```
SIP/2.0 200 OK
Via: SIP/2.0/UDP 192.168.1.100:5060;branch=z9hG4bK12345
From: <sip:34020000002000000001@192.168.1.100>;tag=abc123
To: <sip:34020000002000000001@192.168.1.100>;tag=xyz789
Call-ID: 12345@192.168.1.100
CSeq: 1 REGISTER
Content-Length: 0
```

### 步骤 3-4: 心跳保活

定期发送 NOTIFY 消息保持在线状态。

### 步骤 5-10: INVITE 会话建立

**客户端 → 服务器：INVITE 请求（含 SDP）**

```
INVITE sip:34020000001110000001@192.168.1.100:5060 SIP/2.0
Via: SIP/2.0/UDP 192.168.1.100:5060;branch=z9hG4bK67890
From: <sip:34020000002000000001@192.168.1.100>;tag=def456
To: <sip:34020000001110000001@192.168.1.100>
Call-ID: 67890@192.168.1.100
CSeq: 1 INVITE
Contact: <sip:34020000002000000001@192.168.1.100:5060>
Content-Type: application/sdp
Content-Length: 256

v=0
o=- 0 0 IN IP4 192.168.1.100
s=GB28181 Session
c=IN IP4 192.168.1.100
t=0 0
m=video 10000 RTP/AVP 96
a=recvonly
a=rtpmap:96 PS/90000
m=audio 10002 RTP/AVP 8
a=recvonly
a=rtpmap:8 PCMA/8000
```

**SDP 参数说明：**

| 参数 | 含义 | 示例值 |
|------|------|--------|
| `v=0` | SDP 版本 | 0 |
| `o=` | 会话源 | 用户名 会话 ID 版本 IP 地址 |
| `s=` | 会话名称 | GB28181 Session |
| `c=` | 连接信息 | IP 地址类型和地址 |
| `t=` | 时间 | 开始和结束时间 (0 0 表示持久) |
| `m=` | 媒体描述 | 媒体类型 端口 传输协议 负载类型 |
| `a=` | 媒体属性 | 方向、编码映射等 |

### 步骤 11: RTP 流传输

**RTP 包结构：**

```
 0                   1                   2                   3
 0 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 0 1
+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
|V=2|P|X|  CC   |M|     PT      |       sequence number         |
+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
|                           timestamp                           |
+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+-+
|           synchronization source (SSRC) identifier            |
+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+
|            contributing source (CSRC) identifiers             |
|                             ....                              |
+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+
|                         payload data                          |
+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+=+
```

**头部字段说明：**

| 字段 | 长度 (bit) | 说明 |
|------|-----------|------|
| V (Version) | 2 | RTP 版本，GB28181 中为 2 |
| P (Padding) | 1 | 填充标志 |
| X (Extension) | 1 | 扩展标志 |
| CC (CSRC Count) | 4 | CSRC 标识符数量 |
| M (Marker) | 1 | 标记位 |
| PT (Payload Type) | 7 | 负载类型，96=PS 流，8=PCMA 音频 |
| Sequence Number | 16 | 序列号，用于检测丢包 |
| Timestamp | 32 | 时间戳，用于同步 |
| SSRC | 32 | 同步源标识符 |

### 步骤 12-15: 结束会话

发送 BYE 消息终止会话。

## 代码使用示例

### 1. 初始化并注册

```kotlin
val sipClient = SipClient()

// 初始化
sipClient.init()

// 创建配置
val config = SipClient.SipConfig(
    serverIp = "192.168.1.100",
    serverPort = 5060,
    userId = "34020000002000000001",
    password = "123456",
    domain = "192.168.1.100"
)

// 注册
sipClient.register(config)
```

### 2. 发起视频会话

```kotlin
// 获取本地 IP
val localIp = InetAddress.getLocalHost().hostAddress

// 构建 SDP
val sdpInfo = sipClient.buildSdpInfo(localIp, 10000, 10002)

// 发送 INVITE
sipClient.invite(config, "34020000001110000001", sdpInfo)
```

### 3. 接收 RTP 流

```kotlin
val rtpHandler = RtpStreamHandler()

// 设置 RTP 包接收监听
rtpHandler.onRtpPacketReceived = { packet ->
    Log.d("RTP", "收到 RTP 包：seq=${packet.sequenceNumber}")
}

// 开始接收
rtpHandler.startReceiving(10000)
```

### 4. 结束会话

```kotlin
// 发送 BYE
sipClient.bye(config, callId)

// 停止接收
rtpHandler.stopReceiving()

// 释放资源
sipClient.release()
```

## 注意事项

1. **网络要求**
   - 确保客户端、服务器、设备在同一网络或可路由
   - 开放 UDP 端口用于 RTP 流传输（默认 10000-20000）

2. **设备编码规范**
   - GB28181 设备编码为 20 位数字
   - 格式：8 位行业编码 + 8 位行政区划 + 4 位序号

3. **编码格式**
   - 视频：PS 流封装，H.264/H.265 编码
   - 音频：PCMA (G.711 A 律) 或 G.726

4. **生产环境**
   - 本实现为简化 Demo，生产环境建议使用专业 SIP 库（如 PJSIP、Sofia-SIP）
   - 需要处理更多 SIP 响应码和异常情况

## 参考资料

- [GB/T 28181-2016 国家标准](http://www.gb688.cn/)
- [RFC 3261 - SIP: Session Initiation Protocol](https://tools.ietf.org/html/rfc3261)
- [RFC 3550 - RTP: Real-time Transport Protocol](https://tools.ietf.org/html/rfc3550)
- [CameraX 官方文档](https://developer.android.com/training/camerax)
