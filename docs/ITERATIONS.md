# 迭代证据索引

以下10个源码版本来自本地保存的原始交付 ZIP，本次按版本顺序导入 Git。提交日期是导入日期，不代表原始开发时间。没有独立源码包的 0.3.0 只在 0.3.1 的 manifest 中记录关联安装包摘要，不虚构源码提交。

| 版本 | 源码提交 | 原交付源码包 | 证据 |
|---|---|---|---|
| 0.1.0 | [e13cb855](https://github.com/leodery/shiguang-gallery/commit/e13cb855605495efc76e246f029947fe1d5844eb) | [source.zip](../evidence/0.1.0/source.zip) | [manifest.json](../evidence/0.1.0/manifest.json) |
| 0.2.0 | [38a52175](https://github.com/leodery/shiguang-gallery/commit/38a52175836bd588ea172d0db42cbafdef05e51c) | [source.zip](../evidence/0.2.0/source.zip) | [manifest.json](../evidence/0.2.0/manifest.json) |
| 0.3.1 | [80425402](https://github.com/leodery/shiguang-gallery/commit/80425402d8b153a216c7052a68565349b75cf570) | [source.zip](../evidence/0.3.1/source.zip) | [manifest.json](../evidence/0.3.1/manifest.json) |
| personal.1 | [4f2d9c3c](https://github.com/leodery/shiguang-gallery/commit/4f2d9c3cf44c282c5c46244e4d27fc8cf72d5e7f) | [source.zip](../evidence/personal.1/source.zip) | [manifest.json](../evidence/personal.1/manifest.json) |
| personal.2 | [8f5e3e34](https://github.com/leodery/shiguang-gallery/commit/8f5e3e34883061d654ab59809b9139abffb61c38) | [source.zip](../evidence/personal.2/source.zip) | [manifest.json](../evidence/personal.2/manifest.json) |
| personal.3 | [3de83dad](https://github.com/leodery/shiguang-gallery/commit/3de83dadcc164ef8100281d2dbf8d30541a57496) | [source.zip](../evidence/personal.3/source.zip) | [manifest.json](../evidence/personal.3/manifest.json) |
| personal.4 | [f7ad99ef](https://github.com/leodery/shiguang-gallery/commit/f7ad99ef8997494c8481a5f34bed827e6fb98275) | [source.zip](../evidence/personal.4/source.zip) | [manifest.json](../evidence/personal.4/manifest.json) |
| personal.5 | [4861c38a](https://github.com/leodery/shiguang-gallery/commit/4861c38a01f419091e180d1a4d8f7eebe4fcd1b1) | [source.zip](../evidence/personal.5/source.zip) | [manifest.json](../evidence/personal.5/manifest.json) |
| personal.6 | [ff5ea039](https://github.com/leodery/shiguang-gallery/commit/ff5ea039c1c2e5759349a29265f4bb5a037bf02d) | [source.zip](../evidence/personal.6/source.zip) | [manifest.json](../evidence/personal.6/manifest.json) |
| personal.7 | [b3e1f5a5](https://github.com/leodery/shiguang-gallery/commit/b3e1f5a59f9768aad9d38119ed3861854abcebf4) | [source.zip](../evidence/personal.7/source.zip) | [manifest.json](../evidence/personal.7/manifest.json) |

每版 evidence 目录保存原始源码 ZIP、使用说明、现存验证记录以及交付 APK 的 SHA-256。旧安装包二进制未上传；不能仅靠摘要重新下载它们。当前 main 的代码为 personal.8。测试记录中的电脑端检查不等于 vivo 实机验证。

## 后续实际开发提交

| 版本 | 代码提交 | 源码包 | 验证与交付摘要 |
|---|---|---|---|
| personal.8 | [57b1dba6](https://github.com/leodery/shiguang-gallery/commit/57b1dba6ad1b12a3b05ed975692ebc9f286d9ce8) | [source.zip](../evidence/personal.8/source.zip) | [manifest.json](../evidence/personal.8/manifest.json) |

personal.8 为本次实际开发提交：照片滑选/取消、边缘滚动、自己/朋友/家人明确登记的人脸特征匹配。保留合照与200张试分类。内部打包修订最终交付为 r3；未把中间构建当作独立历史版本。人脸模板与照片未上传，APK本体也未上传。电脑模型样例检查不等于用户本人或Android实机验证。
