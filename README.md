# 🥚 你滷味 (`NeiLouMei`)
![Screenshot of the app](docs/images/app_ui_screenshot.png)

> 『阿茶』——一顆住在你桌面上的茶葉蛋（自備鐵鍋的）<br><br>
> *「欸不是，我的電腦甚麼時候拿來熬茶葉蛋了？啊......下次是不是能烤肉了(⊙_☉)？」*

[![AI Contribution](https://raw.githubusercontent.com/Essk/ai-contribution-level/main/badges/level-4.svg)](https://github.com/Vocaloid2048/NeiLouMei)
![Kotlin](https://img.shields.io/badge/Kotlin-2.1-7F52FF?style=flat&logo=kotlin&logoColor=white)
![Compose Multiplatform](https://img.shields.io/badge/Compose_Multiplatform-Desktop-4285F4?style=flat&logo=jetpackcompose&logoColor=white)
![macOS](https://img.shields.io/badge/mac%20os-%23000000.svg?style=for-the-badge&logo=macos&logoColor=F0F0F0&logoSize=auto)
![Windows](https://img.shields.io/badge/Windows-%23000000.svg?style=for-the-badge&logo=windows&color=0078D6&logoSize=auto)

| <span style="color:#FF99CC">📢 覺得有趣的話，歡迎分享給你的朋友！</span><br> | [GitHub 專案首頁](https://github.com/Vocaloid2048/NeiLouMei) |
|-|-|
| <span style="color:#05C189">📧 提出建議或回報問題</span><br> | [歡迎 Issue 告訴我們](https://github.com/Vocaloid2048/NeiLouMei/issues) |

---

## <span style="color:#C3D630">🚧 請留意！</span>

### 隱私承諾（重要）
- 存檔（`neiloumei.dat` 搭配 CRC32 校驗，支援從舊版 `neiloumei.db` 自動遷移）、設定與進度**全部留在本機**，無帳號、無雲端同步、無任何遙測。
- 輸入計數僅以 30ms 偵測「放開 → 按下」邊緣次數（長按只算 1 次、滾輪不計數），**不讀取按鍵內容、視窗標題或應用名稱**，亦不要求 macOS 輔助使用權限。

### 專案與素材聲明
- 本專案靈感參考自 **VPet** 與 **WuwaTappo** 等桌面寵物作品，並在此基礎上獨立設計與實作。
- 本專案由 [<span style="color:#FF99CC">夜芷冰 (Vocaloid2048)</span>](https://github.com/Vocaloid2048) 企劃設計，並搭配 AI Agent 協作開發程式碼與文件。
- 內建「方團團」系列角色為衍生自《明日方舟：終末地》「融合！山團團！」之非官方粉絲二創像素化外觀，相關原作名稱與角色版權歸鷹角網絡（Hypergryph）及 Gryphline 所有。
- 本專案**完全免費**，不含任何內購與廣告，亦不作任何商業營利用途。

---

## <span style="color:#569CD6">🎮 核心玩法與系統特色</span>

### 🌐 多語言支援（i18n）與系統語系同步
- **四語系完全在地化**：完整支援**繁體中文 (`zh_TW`)、粵語 (`zh_HK`)、簡體中文 (`zh_CN`) 與 English (`en`)**，涵蓋全部選單、設定、商店道具、日常活動、外出出遊與 Mod 說明。
- **動態應用名稱與標題**：依系統／使用者語言自動對應應用程式名稱（`你滷味` / `你卤味` / `NeiLouMei`）與視窗標題（`你滷味 - 阿茶` / `NeiLouMei - Ahcha`）。

### 🔥 熱度、心情與照料
- **滷水鍋三檔溫度**：隨時間自然降溫，呈現沸騰、溫熱、涼透不同滷水色澤與雙層蒸氣效果。
- **心情區間（`-100 .. 100`）**：熱度低於 `30` 且未進行活動時會逐步扣減心情；心情 `≤ 0` 會顯示提示標籤（需禮物／`≤ -80` 需吃藥），跌至 `-100` 倒下後可**免費復活**（等級 `> 1` 扣減 1 等，Lv 1 不扣）。
- **免費自動加熱／購買**：可於「投餵」分頁開啟「自動加熱」（熱度 `< 40` 自動優先使用或購買浪費最少且最實惠的燃料）、「自動買必需品」與「自動買禮物」。

### 🍲 經濟系統、投餵商店與互動禮物
- **打字與互動回饋**：每輸入 **100 字**直接 `+1` 滷汁（不計入活動收益）；每累積 **1000 次**鍵盤／滑鼠互動生成 **1 份禮物**（CD 30 分鐘、上限 5 份，可於懸浮資訊卡水平禮物列點擊領取）。
- **分類商店**：涵蓋 **燃料、湯料、食物（含 `$1` 應急滷水包）、禮物、補品、飾物、？？**，支援搜尋、價格／持有排序、星號置頂與批量購買／使用。

### 🏃 日常活動與外出出遊
- **9 種日常活動**：**讀書、摸魚、編程、打機、畫畫、唱歌、翻滾、操肌、無盡**，各自擁有獨立像素動畫（無盡除外）；掛機途中**不扣心情**、每分鐘即時發放滷汁，並可依 $\lfloor\text{等級}/10\rfloor + 1$ 選擇倍率（搭配溫和邊際遞減消耗曲線）。
- **3 大出遊地點**：**灶台邊、街市、老滷缸**，出發後阿茶會暫時離鍋，依返程預計溫度結算報酬與寶箱，支援提前召回（60% 滷汁）；若意外關閉重啟，未完成活動會結算已得滷汁、未完成出遊會自動退回費用。

### 🎨 外觀自訂（23 位角色 × 5 種承載物 × 12 種飾物）
- **角色外觀**：內建茶葉蛋「**阿茶**」與 **22 位方團團角色**（莊方宜、管理員、伊馮、佩麗卡、潔爾佩塔、別禮、卡繆、夜芷喵、晝雪、梨諾、洛茜、湯湯、艾爾黛拉、萊萬汀、陳千語、餘燼、黎風、弭弗、偵探、提弗洛斯、祀、訣），皆獨立抽離於 `render.skins` 子套件。
- **承載物與三槽位飾物**：支援切換 **滷水鍋、草地墊、竹蒸籠、青花瓷碗、溫泉木桶**，並可為 **頭飾、眼鏡、頸飾** 三個槽位搭配共 12 種飾物，於「外觀」分頁右側即時預覽動畫效果。
- **自動轉檔腳本**：附帶 [`tools/generate_skin_from_image.py`](tools/generate_skin_from_image.py)，可直接將 `.png` / `.svg` 圖片採樣生成對應 `PetSkin` 類別檔。

### 🖥️ 桌面整合與 Windows MSI 升級 pipeline
- **統一 32dp 圓角 TeaPopupWindow**：所有彈窗介面統一採用 `TeaPopupWindow` 容器，並限制可調整尺寸視窗之最小邊長為 `800x640`，確保畫面佈局不擠壓。
- **Windows / macOS 視窗與托盤**：Windows 隱藏工作列按鈕並保留 `Alt+Tab` 與可擷取性；托盤採用 Swing `JPopupMenu`（直達「投餵、活動、外觀、設定」）；全螢幕應用程式自動避讓隱藏。
- **自動化動態版本與 MSI 升級**：整合 `version.properties` 與三段式版本號（`1.0.$buildNumber`），支援 Windows Installer（MSI）無縫覆蓋安裝與升級（`./gradlew :desktopApp:packageReleaseMsi`）。
- **Discord Rich Presence & 音效**：支援即時展示等級、進行中活動、熱度與心情；內建輕量 PCM 合成音效與靜音開關、支援開機自動啟動。

---

## <span style="color:#569CD6">💻 如何在本地運行</span>

<details>
<summary>展開查看建置、測試與皮膚生成指令（JDK 17+）</summary>

```bash
# 1. 克隆專案
git clone https://github.com/Vocaloid2048/NeiLouMei.git
cd NeiLouMei

# 2. 啟動桌面端
./gradlew :desktopApp:run

# 3. 執行核心邏輯與存檔單元測試
./gradlew :shared:jvmTest

# 4. 打包 Windows MSI 安裝檔
./gradlew :desktopApp:packageReleaseMsi

# 5. 打包當前平台發行安裝包
./gradlew :desktopApp:packageDistributionForCurrentOS
```

由 PNG / SVG 生成自訂角色皮膚（需 `pip install pillow cairosvg`）：

```bash
python tools/generate_skin_from_image.py path/to/character.svg --id fang_custom --name 自訂角色
```

</details>

---

## <span style="color:#569CD6">🌿 分支說明</span>

| 分支 | 說明 |
|:--|:--|
| `main` | 穩定發佈分支 |
| `cmp-v2` | Compose Multiplatform (KMP + Desktop JVM) 主力開發線 |
| `dev` | 開發整合分支 |
| `tauri2` | Tauri v2 (Rust + Web/Canvas) 實驗開發線 |
