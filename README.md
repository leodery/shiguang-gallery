# 拾光相册整理 · ReFra personal.8

适合个人使用的安卓本地照片整理扩展。当前版本以 ReFra 5.2.2 官方离线 arm64 APK 为基础，保留原相册/修图功能，并加入独立整理模块。

## 当前功能

- 先按时间与来源试分最多200张，集中多选纠错或整类确认，保存本地样本后再分类其余照片。
- 照片网格划过即选/取消、边缘自动滚动与后续加载，取消手势可撤回这一笔。
- 人物细分自己、朋友、家人，保留合照；清晰单人照片经脸部预览与确认后，可在本机登记 UltraFace/ArcFace 人脸特征。未知人不会默认当作亲友。
- SHA-256 完全重复检索、近似照片整组查看、左右滑动比较、相似/不相似反馈记忆。
- 多选加入待清理，核对后通过 Android 系统回收站授权；实况、待核验和只读分享内容受保护。
- 分类文件夹实体移动、预览、系统授权、操作记录与恢复。

## 实现范围

这是独立 Java 扩展模块及封装脚本，**不是完整 ReFra 上游源码仓库，也不是完整 Gradle 重编译**。构建时保留经过签名校验的官方 APK 负载，增加 DEX 和入口，合并 manifest 并重新签名。上游项目：https://github.com/IacobIonut01/ReFra 。

没有改变 CLIP 编码器权重。内容纠错是整图样本参考；明确登记的人脸身份另用包内 UltraFace/ArcFace，特征存入不参与系统备份的私有目录。两种学习不混用，自动人脸建议全部待复核，也不保证其他照片都能认对。尚未进行 vivo X200s 实机流程验证。测试范围和已知问题见 [版本记录](docs/VERSION_HISTORY.md)。

## 构建

Windows、Python 3、JDK 17、Android Platform 35、Build Tools 35.0.1；封装需安装 `pyaxmlparser`。类别向量重生成/模型样例测试另需 `numpy`、`Pillow`、`onnxruntime`。

先自行下载官方 ReFra 5.2.2 offline WithML arm64 APK，再运行：

```powershell
python build_personal.py --base C:/path/official.apk --java-home C:/path/jdk17 --build-tools C:/path/build-tools/35.0.1 --android-jar C:/path/platforms/android-35/android.jar --output C:/path/ReFra-personal8.apk
```

构建脚本验证官方发布者证书，首次构建会在本机生成个人签名密钥。密钥必须自行安全保管，**不要提交 `signing/`**。不同签名无法覆盖安装：自行新建密钥打出的 APK 不能覆盖此前个人版安装包。

## 文件与许可

- `src/`：Android 整理扩展；`tests/`：JVM 与 Python 检查。
- `assets/shiguang-module/`：类别提示词与向量；模型权重由官方 APK 提供。
- `build_personal.py`、`merge_axml.py`：封装及 manifest 合并。
- `apply_to_source.py`：可选上游源码整合辅助脚本，全量上游构建尚未验证。
- 保留 Apache-2.0 许可证、修改声明与模型来源说明，见 `LICENSE`、`NOTICE.txt`、`licenses/`。

仓库不包含用户照片、个人纠错数据库、签名密钥、密码、API 密钥、构建缓存或官方模型权重。当前安装包约372MB，应通过 GitHub Release 附件分发，不放进 Git 历史。

迭代证据见 [版本提交索引](docs/ITERATIONS.md)。早期10版历史依据现存交付包重建；personal.8 是后续实际开发提交，详见版本索引。

## 人脸与滑选验收边界

31项滑选/角色策略、33项批量清理/人物目录、21项试分类、13项manifest检查通过。两张公开人像的电脑真实模型推理通过，但不是用户独立照片准确率评估。尚未在Android设备验证手势、边缘滚动、模型运行和模板存储。模板与人脸小图从未上传；仓库只保存源码和交付证据，APK未上传。
