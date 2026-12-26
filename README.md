# tokaEconomy

多貨幣餘額、轉帳、兌換、排行榜與交易紀錄。輸入 `/balance` 開啟錢包選單；管理員可調整餘額及管理舊名稱帳戶。

轉帳視窗固定使用已選定帳戶的 UUID。提交時會再核對手續費及兌換可得金額，條件變更就重新確認。錢包、轉帳、兌換與管理使用各自權限，管理入口可獨立於一般使用權限開啟。

[English](#english)

玩家名稱查詢使用線上玩家、已有帳戶與伺服器玩家檔。

- 帳戶以 UUID 為準，金額一律是整數 `long`，資料存在 `storage/sqlite`。
- 餘額先在記憶體更新，由單一背景執行緒存檔；關閉伺服器時最多等 10 秒寫完。
- 貨幣只認 `config.yml` 內的代碼；貨幣名稱寫在設定檔，不在語系檔。

## 玩家指令

| 指令 | 說明 | 權限與預設 |
| --- | --- | --- |
| `/balance`、`/bal`、`/money` | 開啟錢包視窗 | `tokaEconomy.balance`，所有人 |
| `/balance <玩家> [貨幣]` | 文字輸出；看別人需要 `tokaEconomy.see` | `tokaEconomy.balance`，所有人 |
| `/pay <玩家> <金額> [貨幣]` | 轉帳；不寫貨幣用主要貨幣；手續費由轉出方另付 | `tokaEconomy.pay`，所有人 |
| `/exchange <來源貨幣> <目標貨幣> <金額>` | 依匯率兌換，所得無條件捨去；不加參數列出匯率；未設定匯率時會說明 | `tokaEconomy.exchange`，所有人 |
| `/economy top [貨幣] [頁]`、`/topmoney` | 顯示餘額大於 0 的帳戶排行榜 | `tokaEconomy.top`，所有人 |

`tokaEconomy.balance`、`tokaEconomy.pay`、`tokaEconomy.exchange`、`tokaEconomy.top` 分別控制玩家功能，`tokaEconomy.admin` 控制管理功能；管理權限不會自動授予轉帳或兌換。視窗提交時會重新檢查對應權限。

## 玩家視窗

輸入 `/balance` 開啟錢包選單，指定玩家時顯示文字餘額。選單依權限與匯率設定顯示可用功能。

```
錢包：各貨幣餘額
├─ 轉帳：選線上玩家或輸入離線玩家名稱 → 金額＋貨幣 → 確認 → 結果訊息
├─ 兌換：選貨幣組合 → 金額 → 確認 → 結果訊息
├─ 排行榜：選貨幣 → 分頁名次
└─ 交易紀錄：自己的紀錄，分頁
```

| 視窗 | 內容 |
| --- | --- |
| 選玩家 | 搜尋並選擇其他線上玩家，或輸入離線玩家名稱 |
| 轉帳表單 | 輸入金額與貨幣，資料有誤時顯示原因 |
| 轉帳確認 | 對象、金額、手續費、實付合計、轉後餘額；按取消或關閉視窗即取消 |
| 兌換 | 只列有匯率的組合，表單顯示匯率與持有量，確認視窗顯示可得數量 |
| 排行榜 | 只有一種貨幣時略過選貨幣；自己的列加「（你）」，上方顯示名次 |
| 交易紀錄 | 分頁查看自己的紀錄，可依時間排序 |

清單可搜尋、排序及調整每頁數量，各清單分別記住設定，離線後清除。

各指令加 `help` 可看說明，例如 `/pay help`。主控台 console 可用 `/balance <玩家>`、`/economy` 的管理子指令。

## 管理指令

`/economy` 的別名為 `/eco`，權限如下。

| 指令 | 說明 | 權限與預設 |
| --- | --- | --- |
| `/economy see [玩家] [貨幣]`、`/seemoney` | 同 `/balance`；不寫玩家看自己，console 需寫玩家 | 自己不限；看別人與 `/seemoney` 需要 `tokaEconomy.see`，預設 OP |
| `/economy give <玩家> <金額> [貨幣]`、`/givemoney` | 給予 | `tokaEconomy.admin`，預設 OP |
| `/economy take <玩家> <金額> [貨幣]`、`/takemoney` | 扣除 | `tokaEconomy.admin` |
| `/economy set <玩家> <金額> [貨幣]`、`/setmoney` | 設定餘額，可設為 0 | `tokaEconomy.admin` |
| `/economy ledger [玩家] [頁]` | 查詢交易紀錄，新的在前 | `tokaEconomy.admin` |
| `/economy rates` | 列出匯率 | `tokaEconomy.admin` |
| `/economy reload` | 重新讀取貨幣、手續費、匯率、視窗、側欄、相容指令與清理設定，以及語系檔 | `tokaEconomy.admin` |
| `/economy admin` | 開啟管理視窗 | `tokaEconomy.admin` |
| `/economy vacuum` | 立即在背景清理過期的交易紀錄 | `tokaEconomy.admin` |
| `/economy legacy list [頁]` | 列出尚未取回的舊名稱帳戶 | `tokaEconomy.admin` |
| `/economy legacy claim <名稱> <玩家>` | 把舊帳戶餘額併入指定玩家，並寫入交易紀錄 | `tokaEconomy.admin` |
| `/economy legacy drop <名稱>` | 刪除一筆舊帳戶，不給任何人 | `tokaEconomy.admin` |

`/bal`、`/money`、`/topmoney`、`/seemoney`、`/givemoney`、`/takemoney`、`/setmoney` 是啟動時另外註冊的名稱；已被其他插件使用的名稱會略過並寫入 log。`/seemoney`、`/givemoney`、`/takemoney`、`/setmoney` 受設定 `compat-commands` 控制。`tokaEconomy.fee.free` 讓擁有者轉帳不收手續費。

## 設定 config.yml

| key | 預設 | 說明 |
| --- | --- | --- |
| `language` | `zh-TW` | 語系；指令清單上的說明文字需重啟才會更換 |
| `help-lines-per-page` | `8` | help 每頁行數 |
| `top-lines-per-page` | `10` | 排行榜每頁行數 |
| `window-items-per-page` | `10` | 視窗清單每頁預設項目數 |
| `window-items-min`、`window-items-max` | `3`、`30` | 玩家可調的每頁項目數範圍 |
| `window-search-threshold` | `8` | 清單超過幾項才出現搜尋按鈕 |
| `window-icons` | `true` | 按鈕是否顯示圖示 |
| `window-rows-max` | `500` | 排行榜與交易紀錄視窗最多讀取的列數 |
| `compat-commands` | `true` | 是否註冊 `/seemoney`、`/givemoney`、`/takemoney`、`/setmoney` |
| `currencies.<代碼>` | `money`（主要）、`coin` | 代碼 `[a-z0-9]{2,16}`，建立後不可改；`primary` 恰好一種、`symbol`、`initial`（新帳戶起始額）、`fee-min`、`names`（語言對名稱，缺語言用 `language`，再缺用代碼） |
| `fee.rate` | `1` | 轉帳手續費百分比 |
| `fee.min` | `10` | 手續費最低額 |
| `fee-rules` | 空 | 手續費規則，見下 |
| `exchange.rates.<來源>.<目標>` | 空（不開放兌換） | 匯率，所得 = 金額 × 匯率，捨去 |
| `ledger.keep-days` | `365` | 交易紀錄保留天數，0 不限 |
| `ledger.max-rows` | `200000` | 交易紀錄最多筆數，0 不限 |
| `sidebar.show` | `true` | 是否在 tokaDisplay 側欄顯示餘額 |
| `plan.mode`、`plan.fields` | `auto`、`all` | 見「Plan 整合」 |

手續費只在玩家對玩家的轉帳收取，系統加扣與兌換不收。實際費用 = max(最低額, 金額 × 費率) 無條件捨去，再套用規則折扣。

**手續費規則 `fee-rules`**：每條規則的條件須全部符合。

| 條件 | 說明 |
| --- | --- |
| `permission` | 轉出方擁有的權限節點 |
| `min-amount`、`max-amount` | 轉帳金額範圍 |
| `time` | 每日時段 `"HH:mm-HH:mm"`，可跨午夜 |
| `days` | 星期 `mon`…`sun` |
| `dates` | 日期期間 `{from: "2026-12-24", to: "2026-12-26"}`，含頭尾 |
| `count` | `{limit: 3, period: day}`：該週期內前 3 筆轉帳適用；`period` 為 `day`、`week`（週一起算）、`month`、`quarter`，或改用 `from`、`to`；次數由交易紀錄統計 |

效果擇一：`free: true` 或 `discount: 1–100`。同時符合多條時取最優惠的一條；加 `stack: true` 的規則會與之疊加，總折扣最多 100%。

## 側欄餘額 tokaDisplay

搭配 tokaDisplay，可在側欄顯示各貨幣餘額。排列由 tokaDisplay 的 `sidebar.layout` 設定，`sidebar.show: false` 可關閉，`/economy reload` 會更新區段。

區段 owner 為 `tokaEconomy`，id 為貨幣代碼，預設 `money`、`coin`。文字範本位於 `lang/zh-TW.yml` 的 `ui.sidebar`。

## 舊名稱帳戶 legacy

舊帳戶以名稱識別，透過 `Economy.importLegacy` 匯入後保存在 `legacy` 資料集合，由 tokaProfiles 確認後取回，或由管理員指定。

- **自動取回**：tokaProfiles 確認舊名稱屬於哪個帳戶時（啟動時也會補上先前已確認的），餘額加到該帳戶、刪除舊帳戶，並以 `legacy-claim` 寫入交易紀錄。名稱比對不分大小寫；帳戶原有的餘額保留。
- **沒有 tokaProfiles 時不會自動取回**：只以名稱相同登入不會併入，由管理員用 `/economy legacy claim` 決定。
- 同名再次匯入會覆蓋。

## API

靜態入口 `dev.toka.economy.Economy`，於主執行緒呼叫。餘額操作使用記憶體資料；`resolveAsync` 會在背景查詢玩家檔，並回到主執行緒回呼。餘額、加扣、轉帳與兌換可傳入 `Player` 或 `UUID`；建立帳戶、設定餘額及預覽操作使用 `UUID`。

| 方法 | 說明 |
| --- | --- |
| `available()` | 經濟服務是否在運作 |
| `createAccount(UUID, String name)` | 建立帳戶（已存在則只更新名稱）；玩家登入時自動建立 |
| `hasAccount(UUID)` | 帳戶是否存在 |
| `resolve(String name)` | 名稱轉 UUID：線上玩家、已有帳戶者；不讀磁碟 |
| `resolveAsync(String name, Consumer<Optional<UUID>>)` | 同上，再加伺服器玩家檔（背景查詢，主執行緒回呼） |
| `nameOf(UUID)` | 顯示用名稱 |
| `balance(id, 貨幣)` | 餘額在 `Result.balance()` |
| `has(id, 貨幣, 金額)` | 餘額是否足夠 |
| `deposit(id, 貨幣, 金額, Cause)`、`withdraw(...)`、`set(UUID, ...)` | 加、扣、設定 |
| `transfer(from, to, 貨幣, 金額, Cause)` | 玩家對玩家轉帳，含手續費（`Result.fee()`） |
| `previewTransfer(from, to, 貨幣, 金額)` | 只算結果與手續費，不變更 |
| `transferOnce(UUID from, UUID to, 貨幣, 金額, Cause, operationId)` | 不收手續費的轉帳，可用相同 operation ID 重試；回傳 Future，見「可重試的購地扣款與失敗補償」 |
| `movements(UUID, 筆數)` | 帳戶最近的收支，新的在前，最多 500 筆 |
| `exchange(id, 來源, 目標, 金額, Cause)`、`previewExchange(...)` | 兌換與預覽，所得在 `Result.received()` |
| `importLegacy(String name, Map<String,Long> balances, Cause)` | 匯入舊名稱帳戶（同名覆蓋，可重複執行；0 的金額略過）；失敗為 `INVALID_NAME`、`UNKNOWN_CURRENCY`、`INVALID_AMOUNT`、`OVERFLOW` |
| `legacyCount()` | 還沒被取回的舊帳戶數 |
| `currencies()`、`primary()` | 貨幣代碼清單（依設定順序）、主要貨幣 |
| `format(金額, 貨幣, 含符號)` | 千分位格式，如 `$12,345` |
| `currencyName(貨幣, 語言)` | 貨幣名稱 |

`Result(status, amount, fee, balance, received)` 的 `status` 為 `Status`：`OK`、`INVALID_AMOUNT`、`UNKNOWN_CURRENCY`、`NO_ACCOUNT`、`INSUFFICIENT_FUNDS`、`OVERFLOW`、`SAME_ACCOUNT`、`NO_RATE`、`INVALID_NAME`、`NO_LEGACY`、`UNAVAILABLE`。`Cause.of("原因代碼", "插件名")` 會寫進交易紀錄；`transfer` 與 `exchange` 的原因固定為轉帳與兌換，只記錄插件名。轉帳由轉出方付「金額 + 手續費」，對方收到完整金額。

```java
Result r = Economy.transfer(from, to, "money", 500, Cause.of("shop-buy", "myPlugin"));
if (!r.ok()) { /* r.status() */ }
```


### Plan 整合

在 Plan 玩家頁面顯示帳戶與各貨幣餘額（欄位 `account`、`balance.<貨幣代碼>`；伺服器頁另有 `totals` 總量、戶數、平均與 `top` 前十名），欄位文字在語系檔 `plan` 區塊。不提供舊名稱資料、交易對象或交易明細；數值僅供展示，不作結算依據。Plan 缺少或停用不影響經濟功能。

模式 `plan.mode`：`auto`（預設，偵測到可用的 Plan 即啟用）、`enable`（未就緒時提示）、`disable`（不提供資料）。欄位 `plan.fields`：`all`（預設）、`none` 或指定欄位。

管理指令：`/economy plan status`、`/economy plan mode <auto|enable|disable>`、`/economy plan fields <all|none|欄位...>`，變更即時套用並寫回設定。API（主執行緒）：`planStatusJson()`、`configurePlan(String mode, String[] fields)`，null 表示沿用。

停用欄位或修改欄位文字不會刪除 Plan 已保存的資料；資料保留與閱覽權限由 Plan 管理。

### 可重試的獎勵入帳

depositOnce 使用來源、玩家 UUID 與 operation ID 去重；回傳成功前會確認帳戶與收據已寫入儲存。相同 ID 的不同金額或貨幣會拒絕；失敗時以相同 ID 重試，勿產生新 ID。完成回呼可能在背景執行緒，不可直接操作遊戲世界。收據隨帳戶保留；開始使用後不要降版到不支援收據的版本，以免失去去重紀錄。

### 可重試的購地扣款與失敗補償

`Economy.withdrawOnce(UUID, currency, amount, cause, operationId)` 將扣款與收據一起保存；同一玩家、來源及 operation ID 的重試不會再次扣款。重試必須使用相同金額、貨幣與方向，不能把入帳收據當成扣款收據。舊版沒有 direction 的入帳收據仍可讀取，視為 CREDIT。

`Economy.refundWithdrawalOnce(UUID, debitCause, operationId, refundCause)` 依原扣款收據的金額及貨幣補回，不接受外部指定退款金額。兩個 cause 必須使用相同 source；重試與重啟不會重複補回。這是購地失敗的補償，售地退款仍需另外的交易及計價流程。

兩個 API 的 Future 成功才表示已確認保存；儲存錯誤時結果可能尚未確認，請保留原 operation ID 重試。記憶體餘額可能已變動，不可用即時餘額判斷交易是否完成。回傳收據餘額是該筆操作當時的餘額。回呼可能在背景執行緒，操作世界須回到主執行緒。

Land 與 Economy 不是同一份原子交易。Land 仍須先保存交易 journal、固定購地金額與 operation ID，再扣款、保存領地並記錄完成；失敗則記錄待補償並重試，重啟時恢復。價格由 tokaLand 的 pricing 設定計算，折扣與稅務由 tokaRegions 提供。不可在未確認扣款結果時另建新交易，也不可清除收據或降版後重試。插件 API 的 source 不是身分驗證憑證。

## 依賴

### 必要

| 項目 | 用途 |
| --- | --- |
| Nukkit | 伺服器核心 |

### 選用

| 項目 | 用途 |
| --- | --- |
| tokaDisplay | 側邊欄顯示餘額 |
| tokaProfiles | 確認舊名稱帳戶屬於哪位玩家 |
| Plan | 統計展示 |

jar 內已包含，不需另外安裝：tokaStorage（GPL-3.0）、tokaI18n（GPL-3.0）、Gson（Apache-2.0）、SnakeYAML（Apache-2.0）、SQLite JDBC（Apache-2.0）、SLF4J（MIT）。

Java 版本見 `pom.xml`。建置：`build.ps1`。

## 授權

以 [GNU General Public License v3.0](LICENSE) 授權。

Copyright © zisunny104 與貢獻者。

---

# English

Multi-currency economy for Nukkit: balances, transfers with fees, exchange, rankings and a transaction ledger. Accounts are keyed by UUID and amounts are integers.

Set `language: en-US` in `config.yml` for English in-game text.

Wallet, transfer, exchange and administration have separate permissions. Confirmation windows recheck permissions and trade terms before execution. Window transfers keep the selected recipient UUID; changes to fees or exchange proceeds require a new confirmation.

| Command | Purpose | Permission |
|---|---|---|
| `/balance [player] [currency]` | Wallet window or balance | `tokaEconomy.balance`; others need `tokaEconomy.see` |
| `/pay <player> <amount> [currency]` | Transfer | `tokaEconomy.pay` |
| `/exchange <from> <to> <amount>` | Exchange at configured rates | `tokaEconomy.exchange` |
| `/economy top [currency] [page]` | Ranking | `tokaEconomy.top` |
| `/economy give\|take\|set <player> <amount> [currency]` | Adjust balances | `tokaEconomy.admin` |
| `/economy ledger`, `rates`, `reload`, `vacuum`, `legacy` | Administration | `tokaEconomy.admin` |

Currencies, fees and exchange rates are set in `config.yml`. Other plugins use the static entry `dev.toka.economy.Economy` on the main thread:

```java
Result r = Economy.transfer(from, to, "money", 500, Cause.of("shop-buy", "myPlugin"));
```

## Dependencies

**Required**

| Item | Used for |
|---|---|
| Nukkit | Server core |

**Optional**

| Item | Used for |
|---|---|
| tokaDisplay | Balance in the sidebar |
| tokaProfiles | Matching legacy name accounts to players |
| Plan | Statistics |

Bundled libraries are listed in the Chinese section above. Java version: see `pom.xml`. Build: `build.ps1`.

## License

[GNU General Public License v3.0](LICENSE). Copyright © zisunny104 and contributors.

[授權沿革與致謝](ACKNOWLEDGMENTS.md)

## 指令入口

`/economy` 顯示插件簡介與可用入口，`/economy help` 查看完整指令說明。
`/economy menu` 開啟一般視窗，依原有功能權限提供操作。
`/economy admin` 開啟管理視窗，需具備對應管理權限。
後台使用文字指令；視窗需在遊戲內開啟。
