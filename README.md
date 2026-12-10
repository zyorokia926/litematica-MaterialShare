# Litematica MaterialShare

**日本語** | [English](#english)

> [!IMPORTANT]
> 💬 **不具合や改善の報告は、Discord サーバーで受け付けています**: **[参加はこちら(https://discord.gg/42vyNVkdff)](https://discord.gg/42vyNVkdff)**

> [!NOTE]
> 🎬 **紹介動画(7分)**: [日本語](https://youtu.be/CjAb168fg5U) ・ [English](https://youtu.be/9dLOSU39rR4)
> 使い方を、実際の画面で見られます。画像を押すと、YouTube で開きます。
>
> <a href="https://youtu.be/CjAb168fg5U"><img src="docs/video-ja.jpg" alt="紹介動画(日本語)" width="360"></a>
> <a href="https://youtu.be/9dLOSU39rR4"><img src="docs/video-en.jpg" alt="Overview video (English)" width="360"></a>

> [!TIP]
> 機能が多いので、**Ctrl + F** で探したい機能(例: 「保管場所」)を検索してください。下の「機能の一覧」の「↓」からも、その機能にジャンプできます。

**「誰が、どの素材を、いくつ集めるか」を、サーバーの全員で共有する Litematica のアドオンです。**
(Fabric / Minecraft 1.16・1.16.1・1.16.2・1.16.3・1.16.4・1.16.5・1.17・1.17.1・1.18・1.18.1・1.18.2・1.19・1.19.1・1.19.2・1.19.3・1.19.4・1.20.1・1.20.2・1.20.3・1.20.4・1.20.5・1.20.6・1.21・1.21.1・1.21.2・1.21.3・1.21.4・1.21.5・1.21.6・1.21.7・1.21.8・1.21.9・1.21.10・1.21.11・26.1・26.1.1・26.1.2・26.2・26.3)

建築プロジェクトを複数人で進めるとき、Litematica のマテリアルリストを見ながら「その素材は誰が集めるの?」「あと何個足りない?」を、チャットや口頭で確認していませんか。
このアドオンは、マテリアルリストの各行に**担当者と収集数**を表示して、全員の画面でそろえます。


<!-- FEATURES-JA:START -->
## 機能の一覧

| 機能 | ひとこと | 詳しく |
|---|---|---|
| はじめに | 何ができるアドオンか、必要なもの | [↓](#f-ja-start) |
| 設計図を共有する | 設計図やその一部を、みんなで管理できるようにする | [↓](#f-ja-share) |
| 担当を決める | 「担当」ボタンと「＋」ボタン | [↓](#f-ja-claim) |
| 集めた数を記録する | ホイール、クリック、持ち物の取り込み | [↓](#f-ja-amounts) |
| 行を絞り込む | 自分の担当、担当なしなど | [↓](#f-ja-filter) |
| 分担を決める | 人ごとの目標の数を決める | [↓](#f-ja-split) |
| 一括で割り当てる | 担当のいない素材をまとめて振り分ける | [↓](#f-ja-bulk) |
| 素材集めの作業(段取り表) | 何を作る・焼く・切る・採るかを、カードにして分担する | [↓](#f-ja-tasks) |
| ツールの画面 | 4つのタブにまとまった機能の一覧 | [↓](#f-ja-tools) |
| PNG・Excel に書き出す | 進み具合を写真や表にして保存する | [↓](#f-ja-export) |
| シュルカーに詰める | 残りの素材を、シュルカーボックス何箱分かで見る | [↓](#f-ja-shulker) |
| 足りない素材 | まだ集まっていない素材、担当のいないもの | [↓](#f-ja-missing) |
| 手に入れ方とレシピ | 作れない物の手に入れ方。持ち物の横の足りない素材 | [↓](#f-ja-recipes) |
| 自分の合計 | 自分の担当を素材ごとに合計 | [↓](#f-ja-totals) |
| 保管場所と納品 | チェストの範囲を登録し、中身と納品者を記録する | [↓](#f-ja-storage) |
| 覚えた容器と、チェストの登録 | 開けた容器の中身を覚えて、足りない素材を探す | [↓](#f-ja-memory) |
| ゾーン(段ごとに集める) | 設計図を高さで区切り、選んだゾーンの素材だけを出す | [↓](#f-ja-zone) |
| 現場を担当者の色で塗る | まだ置いていないブロックを、担当者の色で見る | [↓](#f-ja-site) |
| 統計と履歴 | 誰がどれだけ集めたか、誰が何をしたか | [↓](#f-ja-stats) |
| 設計図のチャット | その設計図の人たちだけで話す。いない間の動きも出る | [↓](#f-ja-chat) |
| 担当の期限と、放置担当の解除 | 動きのない担当を外す。揃う日の見込み | [↓](#f-ja-deadline) |
| 3D プレビューと仲間の居場所 | 設計図を立体で見る。仲間がどこにいるかも分かる | [↓](#f-ja-preview3d) |
| 時間をさかのぼって再生する | 集めた数と置いた数の移り変わりを、3D プレビューで見る | [↓](#f-ja-replay) |
| 素材の設定 | 優先、代用のメモ、分担、削除 | [↓](#f-ja-items) |
| 余りを共有する | 持て余している素材を、みんなに知らせる | [↓](#f-ja-surplus) |
| ほかの設計図と融通する | ほかの設計図の余りで、足りない素材を埋める | [↓](#f-ja-trade) |
| 原材料の分解図 | 素材を作るのに必要な材料をたどる | [↓](#f-ja-breakdown) |
| 整理と復元 | アーカイブ、ゴミ箱、複製、名前の変更 | [↓](#f-ja-manage) |
| 設定とホットキー | 表示や通知を好みに合わせる | [↓](#f-ja-settings) |
| チャットコマンド | /materialshare で手早く確認 | [↓](#f-ja-commands) |
| サーバーの管理者へ | 導入、設定ファイル、データの保存先 | [↓](#f-ja-server) |
| Paper サーバーで使う | Paper には中継プラグインを入れる | [↓](#f-ja-paper) |
| ウェブで進み具合を見る | スマホやブラウザから、進み具合と担当を見る | [↓](#f-ja-web) |

## 機能の説明

各項目を押すと、説明と写真が開きます。

<a id="f-ja-start"></a>

### はじめに

> <details>
> <summary><b>何ができるアドオンか、必要なもの</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/list.png" width="640" alt="はじめに (list)">
>
> - Litematica MaterialShare は、Litematica のマテリアルリストの各行に「誰が・どの素材を・いくつ集めるか」を表示して、サーバーの全員で同じ内容を見られるようにするアドオンです。
> - 使うには、サーバーと全員のクライアントに同じ jar を入れます。クライアントには Litematica、malilib、Syncmatica も必要です。
> - 設計図を Syncmatica で共有し、Litematica でその設計図のマテリアルリストを開くと、各行の右側に担当の列が出ます。右上のボタン(「共有を開始」または「設計図: …」)で担当管理を始めます。
> - この使い方は、Litematica のメインメニューの「使い方」、マテリアルリストの「ツール」→[表示]→「使い方」、設定のホットキーからいつでも開けます。
> - 操作はすべて履歴に残り、画面が小さくてもボタンが重ならないように作られています。
>
> </details>

<a id="f-ja-share"></a>

### 設計図を共有する

> <details>
> <summary><b>設計図やその一部を、みんなで管理できるようにする</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/project.png" width="640" alt="設計図を共有する (project)">
>
> - マテリアルリスト右上のボタンで、設計図の画面が開きます。ここで設計図全体、または複数の部分(サブリージョン)を選んで共有します。
> - 部分ごとにチェックを入れて「選んだ部分を共有」、まだの部分は「未共有の部分をすべて共有」で、まとめて作れます。共有した部分は「設計図名 / 部分名」という名前になり、部分ごとに担当を管理できます。
> - 共有した設計図は、「アーカイブ」でしまっておくことも、「削除」でゴミ箱に入れることもできます(どちらもあとで戻せます)。
> - 同じ名前の設計図が2つあるときは、ツールの「別名で共有」で区別します。メモ(チェストの座標など)も書き込めて、全員に見えます。
>
> </details>

<a id="f-ja-claim"></a>

### 担当を決める

> <details>
> <summary><b>「担当」ボタンと「＋」ボタン</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/list.png" width="640" alt="担当を決める (list)">
>
> - 各行の右側に担当の列が出ます。「担当」を押すと、その素材があなたの担当になります(もう一度押すと「解除」)。
> - 「＋」を押すと、ほかの人を担当にできます。オフラインの人も、名前の一部を入力して探せます。一覧にいない人は、正確な名前を入力すると探してくれます。
> - 担当者が多い行は、入りきらない分が「+数」になります。「≡」を押すと、その素材を担当する全員の一覧が開き、1人ずつ外せます。
> - 行の左の★は「先に集めたい」の印で、クリックで付け外しできます。ほかの人があなたを担当にしたり、あなたを外したりすると、画面の隅に知らせが出ます。
>
> </details>

<a id="f-ja-amounts"></a>

### 集めた数を記録する

> <details>
> <summary><b>ホイール、クリック、持ち物の取り込み</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/list.png" width="640" alt="集めた数を記録する (list)">
>
> - 担当者の名前の上でマウスホイールを回すと、集めた数が増減します(Shift で大きく。設定で、Ctrl を押しているときだけ変わるようにもできます)。
> - 名前を左クリックすると、数を入力できます(「3s」と書くと3スタック)。Shift + 左クリックは、いま持っている数の取り込みです。右クリックで、その素材の担当から外れます。
> - Ctrl + クリックで、その素材の詳細(分担や納品)の画面が開きます。必要な数に届くと、行が緑になって「Done!」と出ます。
> - 設定の「集めた数を自動で更新する」をオンにすると、画面を開いていなくても、持ち物に合わせて集めた数が増えます(減りません)。
>
> </details>

<a id="f-ja-filter"></a>

### 行を絞り込む

> <details>
> <summary><b>自分の担当、担当なしなど</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/list.png" width="640" alt="行を絞り込む (list)">
>
> - マテリアルリストの上にある絞り込みボタンを押すたびに、表示する行が切り替わります: すべて / 自分の担当 / 担当なし / 未完了 / 優先 / 自分以外 / 担当不足 / 特定の人。
> - 「特定の人」を選ぶと人を選ぶ画面が開き、その人が担当している行だけが出ます。
> - 設定のホットキーでも切り替えられます。
>
> </details>

<a id="f-ja-split"></a>

### 分担を決める

> <details>
> <summary><b>人ごとの目標の数を決める</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/split.png" width="640" alt="分担を決める (split)">
>
> - 素材の詳細画面(Ctrl + クリック、またはツールの「素材の設定」)で、その素材を担当する人ごとに「目標」の数を決められます。
> - 「均等に分ける」で担当者に同じ数ずつ割り振れます。「担当を足す」で人を増やし、「残りを自分に」で未分担を自分の目標にします。人ごとの「外す」で担当から外せます。
> - マウスホイールで、その人の担当する数を増減できます(Shift で大きく)。目標は「3s」(3スタック)のように入力できます。
> - 集めた数のうち倉庫に入れた分は「納品」として別に記録できます。
>
> </details>

<a id="f-ja-bulk"></a>

### 一括で割り当てる

> <details>
> <summary><b>担当のいない素材をまとめて振り分ける</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/bulk.png" width="640" alt="一括で割り当てる (bulk)">
>
> - ツールの「一括割り当て」は、まだ誰も担当していない素材を、選んだ人たちにまとめて振り分けます。量だけでなく種類も考えて、偏らないように割り振ります。すでに担当のいる素材は変わりません。
> - 「担当なしの○件を、すべて自分が担当する」で、全部を自分の担当にもできます。やり直しは、ツールの「全員の担当をリセット」、「1人の担当をリセット」でできます(確認が出ます)。
> - マテリアルリストの「元に戻す」(ホットキーも可)で、直前の操作を取り消せます。
>
> </details>

<a id="f-ja-tasks"></a>

### 素材集めの作業(段取り表)

> <details>
> <summary><b>何を作る・焼く・切る・採るかを、カードにして分担する</b></summary>
>
>
> - ツールの【担当】タブの「作業」は、足りない素材から逆に計算して、「何を、どこで、いくつ作るか」の作業カードを作ります。足りない数は、必要な数から、集めた数と、保管場所にある数(納品した分を除く)を引いたものです。
> - カードは4種類で、作業の順に並びます: 採る(元の材料を集める)、焼く(かまど。燃料の石炭の数も出ます。石炭1個で8個焼けます)、切る(石切台)、作る(作業台)。カードには、できる物と数、材料、担当、状態(まだ・作業中・済み)が出ます。
> - [作業を作り直す]を押すと、今の足りない数で計算し直します。同じ物のカードは、担当と状態をそのまま引き継ぎ、数だけ新しくなります(素材の数が変わっても、勝手には変わりません)。保管場所にある、設計図に無い物(石など)は、材料として先に使う計算になります。
> - [自分がやる]で自分の担当、[外れる]で担当なし、[人を選ぶ]でほかの人を担当にします。[作業中にする]→[済みにする]で状態を進め、[まだに戻す]で戻せます。[自分の作業だけ: オフ]を押すと、自分のカードだけになります。カードはサーバーに保存され、全員に同じものが見えます(1つの設計図に300枚まで)。
> - HUD には、自分が担当で済んでいないカードが3枚まで出ます(設定の「Show my work cards in the HUD」で消せます)。
>
> </details>

<a id="f-ja-tools"></a>

### ツールの画面

> <details>
> <summary><b>4つのタブにまとまった機能の一覧</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/tools0.png" width="640" alt="ツールの画面 (tools0)">
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/tools1.png" width="640" alt="ツールの画面 (tools1)">
>
> - マテリアルリストの「ツール」には、機能が4つのタブに分かれて入っています。
> - 【担当】一括割り当て、作業(段取り表)、担当のリセット、持ち物から担当にする、持ち物の取り込み、納品、素材の設定。
> - 【表示】自分の合計、足りない素材、統計、履歴、最近の動き、余り、ほかの設計図と融通、保管場所、ゾーン、3D プレビュー、原材料、自分の担当一覧、使い方。
> - 【コピー】進み具合を文章でコピー、Discord 用にコピー、足りない素材を「手伝って」の形でコピー、Discord 用(全部、分けて)、CSV に書き出す、設計図のバックアップ。CSV は、ゲームのフォルダの materialshare/exports に、バックアップは materialshare/backups に、日付つきの名前で保存され、場所がチャットに出ます。
> - 【管理】メモ、設計図から更新、複製、名前の変更、アーカイブ、ゴミ箱、別名で共有、設定。
> - 「3D プレビュー」は、設計図を立体で見せます。ドラッグで回し、ホイールで拡大します。右上のボタンで「そのまま」「進み具合」(まだの素材は半透明の青)「担当者」(担当者の色)「素材を選ぶ」(選んだ素材だけが光る)を切り替えます。「ゾーン」のボタンでゾーンの段だけを、高さのつまみで上の段を隠して中を見られます。大きな設計図は、遠くを粗く描くので重くなりません。
> - 新しい機能は、それぞれのページにあります: 「PNG・Excel に書き出す」「シュルカーに詰める」「覚えた容器と、チェストの登録」「設計図のチャット」「担当の期限と、放置担当の解除」「3D プレビューと仲間の居場所」「手に入れ方とレシピ」。現場の色分けは、向きや状態の違いを橙、余計なブロックを紫の枠で示します(設定「向きや状態の違いも示す」「余計なブロックも示す」)。
>
> </details>

<a id="f-ja-export"></a>

### PNG・Excel に書き出す

> <details>
> <summary><b>進み具合を写真や表にして保存する</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/export_png.png" width="640" alt="PNG・Excel に書き出す (export_png)">
>
> - ツールの【コピー】にある[PNG に書き出す]は、進み具合の帯と、素材ごとのアイコン・必要・集めた・残り・担当の表を、写真(PNG)にして保存します。Discord などにそのまま貼れます。素材が多いと複数枚になります。
> - [Excel に書き出す]は、素材ごとの必要数・集めた数・残り・状態(集め中/済み/担当なし)・担当と、人ごとの合計を、Excel の表(.xlsx)にして保存します。Google スプレッドシートでも開けます。
> - どちらも、ゲームのフォルダの materialshare/exports に、設計図の名前と日時つきで保存され、場所がチャットに出ます。
>
> </details>

<a id="f-ja-shulker"></a>

### シュルカーに詰める

> <details>
> <summary><b>残りの素材を、シュルカーボックス何箱分かで見る</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/shulker.png" width="640" alt="シュルカーに詰める (shulker)">
>
> - ツールの【見る】にある[シュルカーに詰める]は、残りの素材を、多い物から順にシュルカーボックス(27 枠)へ詰めたときの一覧です。1 枠に 1 スタックで、入りきらない分は次の箱へ続きます。
> - 左上のボタンで[自分の担当](自分の担当の残り)と[足りない全部](設計図で足りない素材の全部)を切り替えます。
> - 半箱(13.5 スタック)以上ある素材は、マテリアルリストと原材料の一覧の数にも「シュルカー何箱分」が添えられます。
>
> </details>

<a id="f-ja-missing"></a>

### 足りない素材

> <details>
> <summary><b>まだ集まっていない素材、担当のいないもの</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/missing.png" width="640" alt="足りない素材 (missing)">
>
> - ツールの「足りない素材」は、まだ集まっていない素材の一覧です。担当のいない素材が先に、次に残りの多い素材が並びます。
> - 「担当にする」でそのまま自分の担当にでき、「詳細」でその素材の画面が開きます。担当者の名前に赤い「!」が付いているのは、3日以上なにも操作していない人です。
> - 上の検索窓で絞り込めます。
>
> </details>

<a id="f-ja-recipes"></a>

### 手に入れ方とレシピ

> <details>
> <summary><b>作れない物の手に入れ方。持ち物の横の足りない素材</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/detail.png" width="640" alt="手に入れ方とレシピ (detail)">
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/strip.png" width="640" alt="手に入れ方とレシピ (strip)">
>
> - 素材の詳細には、レシピのない物(掘る物、取引、モブのドロップなど)の「手に入れ方」が出ます。原材料の分解図にも出ます。
> - REI・EMI・JEI のどれかが入っていると、素材の詳細・分解図・足りない素材に[レシピを見る]が出て、そのMODのレシピ画面を開きます。入っていなければ、ボタンは押せません。
> - 持ち物の画面(サバイバル)を開くと、右に「足りない」の帯が出て、選んでいる設計図で自分の担当と担当のいない素材の残りと、今いくつ持っているかを見られます(設定「持ち物の横に足りない素材」)。
> - 原材料の分解図では、[数えない]で素材を外し、「×N 個分」で何個分作るかを変え、[材料の選び方]でタグの材料(どの板材でもよい、など)に使う物を選べます。
>
> </details>

<a id="f-ja-totals"></a>

### 自分の合計

> <details>
> <summary><b>自分の担当を素材ごとに合計</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/totals.png" width="640" alt="自分の合計 (totals)">
>
> - ツールの「自分の合計」は、あなたが担当してまだ集めていない数を、すべての設計図にわたって素材ごとに足し合わせます。1回の採掘で何を持ち帰ればいいかが、一目でわかります。
> - 「自分の担当一覧」では、設計図ごとの担当をそのまま見られます(優先の★のものが先です)。
> - 集める素材の残りは、ゲーム画面の右下にも常に出ます(設定でオフにでき、「HUDの位置を設定」でドラッグして好きな場所に置けます。行数も変えられます)。素材ごとに、集めた数/必要数、自分の納品の数、倉庫に入っている数、あと何個かが並びます。
>
> </details>

<a id="f-ja-storage"></a>

### 保管場所と納品

> <details>
> <summary><b>チェストの範囲を登録し、中身と納品者を記録する</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/storage_chat.png" width="640" alt="保管場所と納品 (storage_chat)">
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/storage.png" width="640" alt="保管場所と納品 (storage)">
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/stock.png" width="640" alt="保管場所と納品 (stock)">
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/storage_world.png" width="640" alt="保管場所と納品 (storage_world)">
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/find.png" width="640" alt="保管場所と納品 (find)">
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/take.png" width="640" alt="保管場所と納品 (take)">
>
> - チェストを置いてある場所を、プロジェクトに教えられます。範囲は最大16か所まで登録でき、離れていても構いません。
> 1. 範囲の一つの角を見て「保管場所の角A」のキー、反対の角を見て「角B」のキーを押します(キーは設定のホットキーで決めます)。
> 2. 2つの角に印をつけると、チャットに「[ここをクリックして、保管場所に登録する]」と出ます。クリックすると登録の画面が開くので、[印をつけた角を登録]を押して名前をつけます(ツールの[表示]→「保管場所」からも開けます)。印を間違えてつけたときは、その画面の[印を消す]、設定のホットキー、または /materialshare storage clear で消せます。登録すると印は自動で消えます。
> - 登録した範囲は、ゲーム内に色つきの枠で表示されます。選んでいる設計図の範囲だけが出て、設計図を切り替えると表示も切り替わります(設定でオフにできます)。
> - すでに素材が入っているチェストを範囲に入れた場合も、その中身が数えられます。シュルカーボックスの中の素材も数えられ、「中身」の画面には「石 ×200 (3スタック + 8個)」のように、スタックでも表示されます。
> - 自分が担当している素材を範囲の中のチェストに入れると、チェストを開いているあいだに「納品」として記録され、出すと減ります。シュルカーボックスごと入れた場合も、中身が納品になります。ゲーム画面の隅の残り表示と、マテリアルリストの各行(「倉庫 N」)の数も、すぐに更新されます。ホッパーなど、人の操作でない出し入れは、中身の数にだけ反映されます。
> - 素材を探すとき: マテリアルリストで、倉庫にある素材の行の合計(「倉庫 N」のところ)をクリックすると、その素材が入ったチェストが、壁越しに金色に光り、いちばん近いチェストまでの距離がホットバーの上に出ます。もう一度クリックすると消えます。保管場所の中でチェストを開くと、上に[必要な分を取り出す]が出ます。押すと、設計図にまだ置かれていない分から、持っている分を引いた数だけ、そのチェストから持ち物に移ります(ゾーンを選んでいるときは、そのゾーンの分だけ)。
> - 対象のブロックは、チェスト、トラップチェスト、樽、シュルカーボックス、ホッパー、ドロッパー、ディスペンサー、醸造台、書見台(置いた本)、ジュークボックス(入れたディスク)です。エンチャントテーブルと大釜はアイテムを持たないので、対象外です。エンダーチェストは場所ではなく持ち主の収納なので、範囲には入りません。そのかわり、自分のエンダーチェストの中身(中のシュルカーボックスも)は「持っている数」に入ります。素材の行のツールチップに「エンダーチェストに N 個」と出て、集めた数の自動更新と[持ち物から担当にする]にも足されます(設定「エンダーチェストも数える」でオフにできます)。
>
> </details>

<a id="f-ja-memory"></a>

### 覚えた容器と、チェストの登録

> <details>
> <summary><b>開けた容器の中身を覚えて、足りない素材を探す</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/memory.png" width="640" alt="覚えた容器と、チェストの登録 (memory)">
>
> - チェスト・樽・シュルカーボックス・ホッパーなどを開けると、その中身を自分のパソコンに覚えます(サーバーごと。ほかの人には送りません)。最後に開けたときの中身なので、今と違うことがあります。
> - ホットキー「覚えた容器から探す」を押すと、選んでいる設計図で足りない素材が入った容器(96 ブロック以内)が、壁越しに光ります。もう一度押すと消えます。
> - ツールの【見る】の[覚えた容器]で、覚えた容器の一覧を見て、素材の名前で探せます。[忘れる]で1つ、[全部忘れる]でこのサーバーの分を全部消します。設定「開けた容器を覚える」で止められます。
> - 保管場所の中のチェストを開くと、[中身を登録]と[全部入れる]が出ます。[中身を登録]は、今チェストに入っている素材を「このチェストに入れる物」として全員に共有します。[全部入れる]は、持ち物のうち登録した素材を全部そのチェストへ移します。[登録を消す]で戻します。
>
> </details>

<a id="f-ja-zone"></a>

### ゾーン(段ごとに集める)

> <details>
> <summary><b>設計図を高さで区切り、選んだゾーンの素材だけを出す</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/zone.png" width="640" alt="ゾーン(段ごとに集める) (zone)">
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/zone_list.png" width="640" alt="ゾーン(段ごとに集める) (zone_list)">
>
> - 大きな設計図を、高さ(段)で区切って、少しずつ集められます。「今夜は 1〜10 段目の土台だけ」のように使います。
> 1. 設置した設計図のマテリアルリストで[ツール]を開き、「見る」のタブの[ゾーン (0)]を押して、[ゾーンを追加]を押します。
> 2. 「1-10 土台」のように、段の範囲と名前を入れます。段は、設計図のいちばん下を 1 段目として数えます(置いた場所の高さは関係ありません)。その段に要る素材が設計図から数えられ、サーバーの全員と共有されます。
> 3. ゾーンの[選ぶ]を押すと、マテリアルリストと HUD(残り表示)が、そのゾーンに要る素材だけになります。HUD の題名にゾーンの名前と進み具合が出て、素材の行のツールチップに「ゾーン「土台」: 集めた数/必要数」が出ます。どのゾーンを選ぶかは、自分だけの設定です。[絞り込みをやめる]で全体に戻ります。
> - 担当と集めた数は、ゾーンに分かれず、設計図全体で1つのままです。ゾーンの進み具合は、素材ごとに「集めた数(ゾーンの必要数まで)」を足して出します。ゾーンは1つの設計図に16個まで作れ、[消す]で全員から消えます。
>
> </details>

<a id="f-ja-site"></a>

### 現場を担当者の色で塗る

> <details>
> <summary><b>まだ置いていないブロックを、担当者の色で見る</b></summary>
>
>
> - 建てている現場で、まだ置いていないブロックを、その素材の担当者の色で薄く塗ります。誰の担当が遅れているかが、目で分かります。担当が複数の素材は、集めた数の割合でまだらに、担当のいない素材は灰色に塗ります。違うブロックが置いてある所は、赤い枠で囲みます。置き済みの所は塗りません。
> - Litematica で選んでいる配置(表示がオンのもの)と、実際の世界を比べます。読み込まれているチャンクだけを、少しずつ数えます。設定の「現場を担当者の色で塗る」(初期値はオフ)か、ホットキー「現場の色の表示を切り替える」で表示を切り替えます。塗る範囲は、自分から「現場を塗る範囲」ブロックまで(初期値 48)です。
> - 正しく置いたブロックの数は、素材ごとに数えて、サーバーで全員に共有します(設定の「置いた数を数えて共有する」。初期値はオン)。HUD の見出しに「置いた ○%」、ウェブ画面に「置いた数」が出ます。数は、最後にそのチャンクを数えた人の値です。
>
> </details>

<a id="f-ja-stats"></a>

### 統計と履歴

> <details>
> <summary><b>誰がどれだけ集めたか、誰が何をしたか</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/stats.png" width="640" alt="統計と履歴 (stats)">
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/history.png" width="640" alt="統計と履歴 (history)">
>
> - 「統計」は、誰がどれだけ集めたかを多い順に並べます(3日以上動きのない人には「○日動いていません」と出ます)。
> - 「履歴」は、いつ・誰が・何をしたかの記録です。検索窓で、素材名・操作の種類・人の名前から絞り込めます。
> - 「最近の動き」は、すべての設計図の最近の変更を新しい順に並べます。
> - 素材が揃ったときや設計図が完成したときは、画面の隅に知らせが出ます(チャットにも出す設定があります)。
>
> </details>

<a id="f-ja-chat"></a>

### 設計図のチャット

> <details>
> <summary><b>その設計図の人たちだけで話す。いない間の動きも出る</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/chat.png" width="640" alt="設計図のチャット (chat)">
>
> - ツールの【見る】の[チャット]は、その設計図に参加している人(または選んでいる人)にだけ見えるチャットです。[書く]で送ります。最新の 100 件を残します。
> - ゲーム中は /msc <文> で、選んでいる設計図のチャットに送れます。届いた文は、ゲームのチャット欄にも出ます(設定「設計図のチャットを出す」)。
> - 30 分以上いなかったあとで入ると、いない間に何があったか(動いた人数、集まった数、揃った素材、完成、あなたの作業と残り)が、画面の隅とチャット欄に出ます(設定「いない間の動きを知らせる」)。
> - 持ち物に、自分の担当(または担当のいない素材)の残り以上を持っていると、1回だけ知らせます(設定「足りるだけ持っていたら知らせる」)。
>
> </details>

<a id="f-ja-deadline"></a>

### 担当の期限と、放置担当の解除

> <details>
> <summary><b>動きのない担当を外す。揃う日の見込み</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/deadline.png" width="640" alt="担当の期限と、放置担当の解除 (deadline)">
>
> - 素材の詳細の[担当の期限]で、担当者ごとに期限をつけられます。[+1日][+7日]でのばし、[期限なしに]で外します。期限が過ぎても 1 個も集めていない人は、サーバーが担当を外します(1 分ごとに確かめます)。集めた分があれば外れません。
> - ツールの【管理】の[放置担当の解除]は、何日も動きのない人の担当を、集めた数が 0 の物だけ外す設定です。押すたびに「しない」「1 日」「3 日」「7 日」「14 日」「30 日」「サーバーの設定」と変わります。外したことは履歴に残ります。
> - 直近 7 日の集まる速さから、「このままだと ○月○日ごろ揃います」という見込みを出します。/materialshare progress、ウェブの画面、HUD(設定「HUD に揃う日の見込み」)に出ます。記録が少ないあいだは出ません。
>
> </details>

<a id="f-ja-preview3d"></a>

### 3D プレビューと仲間の居場所

> <details>
> <summary><b>設計図を立体で見る。仲間がどこにいるかも分かる</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/p3d.png" width="640" alt="3D プレビューと仲間の居場所 (p3d)">
>
> - ツールの【見る】の[3D プレビュー]は、設計図を立体で見せます。ドラッグで回し、ホイールで拡大します。右上のボタンで「そのまま」「進み具合」「担当者」「素材を選ぶ」を切り替えます。高さのつまみで上の段を隠して中を見られます。
> - 開いているあいだは、同じ世界にいる仲間(MOD を入れた人)の位置を 1 秒ごとに受け取り、立っている場所に顔と名前を出します。設計図を回転・反転して置いていても、設計図の上の正しい場所に出ます。
> - 左上の[再生]は、使い方の「時間をさかのぼって再生する」を見てください。
>
> ⚠️ **ver ごとの注意**: 3D プレビュー(リプレイを含む)は、Minecraft 1.16〜1.21.4 で使えます。1.21.5〜1.21.11 と 26.1〜26.3 では使えません([3D プレビュー]のボタンは灰色になります)。理由: 3D プレビューは Minecraft の描画のしくみ(OpenGL のバッファーとシェーダー)で設計図を直接描いています。1.21.5 でこのしくみが新しいもの(パイプラインとレンダーパス)に置き換わり、26.x では画面の描き方と描画の裏側(Vulkan にも対応)がさらに変わりました。描画の部分を新しいしくみ向けに書き直す必要があり、まだ終わっていません。無理に動かすとゲームが落ちるおそれがあるので、ボタンを灰色にしています(書き直しは今後の ver で行う予定)。
>
> </details>

<a id="f-ja-replay"></a>

### 時間をさかのぼって再生する

> <details>
> <summary><b>集めた数と置いた数の移り変わりを、3D プレビューで見る</b></summary>
>
>
> - [ツール]の「見る」タブの[3D プレビュー]で、左上の[再生]を押すと、プロジェクトの進み具合を時間に沿って見られます。
> - 下のつまみを動かすと、その時点の様子になります。[再生]で時間が進み、[止める]で止まります。その右のボタンで速さを変えます(初めは「全体を10秒で」。ほかに「×1時間/秒」など、1秒で進む時間)。開いたときと、最後まで再生したときは、つまみが「今」についていきます。つまみの上の白い印は、変化があった時間です。
> - ブロックは、置いた分は本来の色、集めたがまだ置いていない分は青緑、まだの分は半透明で見せます(素材ごとの割合)。右には、その時点の「集めた」「置いた」の割合と、人ごとの集めた数の帯が出ます。
> - サーバーは、集めた数と置いた数(「現場を担当者の色で塗る」で数えたもの)が変わったときだけ、1秒ごとに記録します。1プロジェクト 2 万件までで、1日より前は1時間に1つ、30日より前は1日に1つに間引きます。この機能より前の分は、履歴の「集めた数」から粗く作ります。動画の書き出しはありません(F2 のスクリーンショットや、録画ソフトで撮ってください)。
>
> </details>

<a id="f-ja-items"></a>

### 素材の設定

> <details>
> <summary><b>優先、代用のメモ、分担、削除</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/iteminfo.png" width="640" alt="素材の設定 (iteminfo)">
>
> - ツールの「素材の設定」では、素材ごとに「優先」の印(★)と「代用」のメモを書き込めます。全員に見えます。優先の素材は一覧で★が付き、進み具合のコピーの先頭に並びます。
> - 「詳細」から分担と納品の画面を開けます。素材は削除することもでき、削除した素材は担当や数ごと「削除した素材」から戻せます。
> - 設計図を作り直したときは、ツールの「設計図から更新」で、新しい素材を加え、必要な数を合わせます(いらなくなった素材は残ります)。
>
> </details>

<a id="f-ja-surplus"></a>

### 余りを共有する

> <details>
> <summary><b>持て余している素材を、みんなに知らせる</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/surplus.png" width="640" alt="余りを共有する (surplus)">
>
> - ツールの「余り」は、持て余している素材をほかの人に知らせる場所です。[余りを登録]で持ち物から選び、出す数を入力します(0で取り消し)。
> - ほしい人は[もらう]を押すと、その数だけ余りから引かれます。実際の受け渡しは、ゲーム内で行います。その設計図で必要な素材には印が付きます。
>
> </details>

<a id="f-ja-trade"></a>

### ほかの設計図と融通する

> <details>
> <summary><b>ほかの設計図の余りで、足りない素材を埋める</b></summary>
>
>
> - サーバーで同時に進む設計図どうしで、素材を回し合えます。ツールの【表示】タブの「ほかの設計図と融通」を開くと、あなたが参加している設計図どうしで、「片方の余り」と「もう片方の足りない数」が同じ素材の組み合わせが並びます(参加していない設計図や、アーカイブした設計図は出ません)。
> - 余りは2種類です: 「余りの共有」に出された数(出した人の顔が出ます)と、保管場所に必要より多く入っている数(設計図に無い物は全部)。足りない数は、必要な数から、集めた数と、保管場所にある数(納品した分を除く)を引いたものです。いま開いている設計図に足りない組み合わせが上に来ます。
> - [もらう]を押して数を入力すると、足りない設計図の、あなたの「集めた数」に足されます(担当でなければ担当になります)。余りの共有から引かれ、保管場所の分は「持ち出し待ち」として、チェストから減るまで二重に出ません。両方の設計図の履歴に残ります。物の受け渡しは、ゲーム内で行ってください。[最新にする]で、組み合わせを計算し直します。
>
> </details>

<a id="f-ja-breakdown"></a>

### 原材料の分解図

> <details>
> <summary><b>素材を作るのに必要な材料をたどる</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/breakdown.png" width="640" alt="原材料の分解図 (breakdown)">
>
> - ツールの「原材料」は、クラフトのレシピをたどって、必要な素材を作るための元の材料の数を計算します。色分けしたマップで、設計図 → 作る素材 → 途中の素材 → 元の材料 の流れを見られます。
> - 「残りで計算」と「全体で計算」を切り替えられ、「原材料の合計(一覧)」で元の材料だけの一覧も見られます。かまどで焼くものや拾うものは、そこで止まります。ホットキーで直接開くこともできます。
>
> ⚠️ **ver ごとの注意**: Minecraft 1.21.2 以降は、サーバーがレシピをプレイヤーに送りません。原材料の分解図は、1人用と、LAN に公開した人では使えますが、マルチのサーバーでは空になることがあります。
>
> </details>

<a id="f-ja-manage"></a>

### 整理と復元

> <details>
> <summary><b>アーカイブ、ゴミ箱、複製、名前の変更</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/trash.png" width="640" alt="整理と復元 (trash)">
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/tools3.png" width="640" alt="整理と復元 (tools3)">
>
> - 終わった設計図は「アーカイブへ移動」でしまっておけます(データは残り、いつでも戻せます)。削除した設計図は「ゴミ箱」に入り、そこから復元するか、完全に削除できます。
> - 「複製」は、同じ素材の新しい設計図を作ります(人を残す / 素材だけ、の2通り)。「名前の変更」は、「設計図名 / ○○」の○○を変えます。
> - どれも、誰が操作したかが履歴に残ります。
>
> </details>

<a id="f-ja-settings"></a>

### 設定とホットキー

> <details>
> <summary><b>表示や通知を好みに合わせる</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/config.png" width="640" alt="設定とホットキー (config)">
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/hudplace.png" width="640" alt="設定とホットキー (hudplace)">
>
> - 設定は、Litematica のメインメニューの「MaterialShare 設定」、設計図の画面の[設定]、Mod Menu から開けます。
> - 担当の列や顔の表示、ツールチップ、完了や割り当ての通知、ホイールの増減量、納品の段階を使うか、HUD(残り表示)とその位置、HUD に作業カードを出すか、保管場所の表示、エンダーチェストも数えるか、などを変えられます。
> - キーボードでも操作できます: Tab / Shift+Tab でボタンや入力欄を順に選び、矢印キーで隣のボタンへ、Enter か Space で押します。
> - 「ホットキー」のタブでは、設定画面、設計図画面、原材料、担当列の切り替え、残り表示の切り替え、持っているアイテムを担当にする、元に戻す、絞り込みの切り替え、保管場所の角A・B、角の印を消す、使い方、のキーを決められます。
> - 現場を担当者の色で塗る表示、その範囲、置いた数を数えて共有するかも、ここで変えます(ホットキー「現場の色の表示を切り替える」もあります)。
> - 新しい設定: 足りるだけ持っていたら知らせる、設計図のチャットを出す、いない間の動きを知らせる、持ち物の横に足りない素材、HUD に揃う日の見込み、開けた容器を覚える、向きや状態の違いも示す、余計なブロックも示す。新しいホットキー: 覚えた容器から探す。
>
> </details>

<a id="f-ja-commands"></a>

### チャットコマンド

> <details>
> <summary><b>/materialshare で手早く確認</b></summary>
>
>
> - `/materialshare help` — コマンドの一覧
> - `/materialshare progress` — 選んでいる設計図の進み具合
> - `/materialshare mine` — 自分の未完了の担当
> - `/materialshare surplus` — 出されている余り
> - `/materialshare storage` — 保管場所の画面を開く
> - `/materialshare storage clear` — 角の印を消す
> - `/materialshare projects` — 共有している設計図と進み具合
> - `/materialshare select <名前>` — 設計図を選ぶ
> - `/materialshare web` — 進み具合のウェブページ(あなた専用のリンク)
> - `/materialshare web reset` — リンクを作り直す
> - コマンドは手早く見るためのものです。ほかの操作は、マテリアルリストの画面で行います。
> - `/materialshare chat <文>` — 選んでいる設計図のチャットに書く(文なしで画面を開く。短く /msc でも同じ)
>
> </details>

<a id="f-ja-server"></a>

### サーバーの管理者へ

> <details>
> <summary><b>導入、設定ファイル、データの保存先</b></summary>
>
>
> - サーバーには、このMODと Fabric API、malilib、Syncmatica を入れます(Litematica は不要です)。全員のクライアントに同じverの jar が必要で、verが合わないと参加時に理由が表示されます。
> - 初回の起動で config/litematica_materialshare_server.json が作られます。「maxProjects」で、同時に共有できる設計図の数(1〜64)を決められます。
> - データはサーバーのワールドに保存されます。MODを入れた全員が全プロジェクトを見られ、誰でも編集できます(操作は履歴に残ります)。保管場所のチェストの中身は、サーバーが読み込んでいる場所だけ数えられます。
> - 設定ファイルの「web」で、ブラウザで見られる進み具合のページ(見るだけ)を有効にできます(初期はオフ。使い方の「ウェブで進み具合を見る」)。
>
> </details>

<a id="f-ja-paper"></a>

### Paper サーバーで使う

> <details>
> <summary><b>Paper には中継プラグインを入れる</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/paper_tools.png" width="640" alt="Paper サーバーで使う (paper_tools)">
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/ja/paper_chat.png" width="640" alt="Paper サーバーで使う (paper_chat)">
>
> - Paper のサーバーでは、MOD の代わりに Paper 用の中継プラグイン(litematica-materialshare-paper-<ver>.jar)を plugins に入れます。クライアントは今までどおり MOD を入れます。
> - 使えるもの: 設計図の共有、担当、集めた数、履歴、余り、作業カード、チャット、ゴミ箱、アーカイブ、見込み日、放置担当の解除と期限、仲間の居場所。
> - 使えないもの(世界を読む機能): 保管場所、置いた数、現場の色分け、ゾーン、融通、ウェブ画面、Discord、チェストの登録、再生。参加するとチャットに知らせが出て、ツールのそのボタンは灰色になります(押せません)。
> - データは plugins/MaterialShare/data.bin に保存されます。ver が合わないクライアントは、参加の直後に理由つきで切られます。
>
> </details>

<a id="f-ja-web"></a>

### ウェブで進み具合を見る

> <details>
> <summary><b>スマホやブラウザから、進み具合と担当を見る</b></summary>
>
>
> - ゲームの外から、ブラウザで進み具合を見られます(見るだけで、書き換えはできません)。サーバーの管理者が有効にしたときだけ使えます。
> - チャットで /materialshare web と打つと、あなた専用のリンクが出ます。クリックするとブラウザで開きます。スマホで見るときは、リンクをスマホへ送って開きます。
> - 見られるもの: あなたが参加している設計図の一覧、全体とゾーンごとの進み具合、素材ごとの必要数・集めた数・担当、足りない素材、人ごとの統計。30 秒ごとに新しくなります。管理者のリンクでは、すべての設計図を見られます。素材の名前は、サーバーの言語(ふつうは英語)で出ます。
> - リンクは人に渡さないでください。渡してしまったら /materialshare web reset で作り直すと、古いリンクは使えなくなります。
> - 管理者へ: config/litematica_materialshare_server.json の「web」で、enabled を true にします。port は待ち受けるポート(初期 8790)、bind は 127.0.0.1 ならサーバーの PC からだけ、0.0.0.0 なら同じネットワークのほかの機器からも開けます。HTTPS はありません。インターネットに出すときは、HTTPS のリバースプロキシを前に置いてください。
>
> </details>

### 設定・ホットキーの一覧

> <details>
> <summary><b>設定・ホットキーの一覧</b></summary>
>
> | 名前 | 内容 |
> |---|---|
> | 担当状況の列を表示 | マテリアルリストの各行の右側に、担当状況の列を表示します。 |
> | 担当者の顔を表示 | 担当者の名前の横に、スキンの顔を表示します。 |
> | ツールチップを表示 | ボタンや担当者にカーソルを乗せたとき、操作の説明を表示します。 |
> | 完了した行を強調 | 必要数を集め終えた行を、薄い緑で強調します。 |
> | クリック音を鳴らす | 担当ボタンなどを押したとき、クリック音を鳴らします。 |
> | 同名の設計図を自動で選ぶ | マテリアルリストを開いたとき、設計図と同じ名前の設計図を自動で選びます。 |
> | 完了を知らせる | 素材が揃ったとき、設計図が完成したときに、画面の隅に知らせを出します。 |
> | 集めた数を自動で更新する | 画面を開いていなくても、持ち物に合わせて、自分が担当している素材の集めた数を増やします(減らしません)。 |
> | エンダーチェストも数える | 自分のエンダーチェストの中身(中のシュルカーボックスも)を「持っている数」に入れます。ツールチップ、集めた数の自動更新、[持ち物から担当にする]に使います。 |
> | ホイールの増減量 | 担当者の上でホイールを回したときに増減する数です。 |
> | Shift + ホイールの増減量 | Shift を押しながらホイールを回したときに増減する数です(64 = 1スタック)。 |
> | 設定画面を開く | この設定画面を開きます。 |
> | 設計図画面を開く | マテリアルリスト画面を開いているとき、設計図画面を開きます。 |
> | 担当状況の列の表示を切り替える | 「担当状況の列を表示」を切り替えます。 |
> | 操作を元に戻す | マテリアルリスト画面を開いているとき、直前の操作を元に戻します。 |
> | 表示する行を切り替える | マテリアルリスト画面を開いているとき、表示する行(すべて / 自分の担当 / 担当なし / 未完了 / 優先 / 自分以外 / 担当不足)を切り替えます。 |
> | 担当を外すときに確認する | 担当者を項目から外す前に、確認のダイアログを出します。 |
> | 完了をチャットにも出す | 完了のお知らせを、画面の隅だけでなくチャット欄にも表示します。 |
> | 自分に関わる完了だけ知らせる | オンにすると、自分が担当している素材の完了と、自分が担当を持つ設計図の完成だけ知らせます。 |
> | 個数をスタックでも表示 | ツールチップに、必要数を「10 スタック + 60 個」のようにも表示します。 |
> | 担当にされたら知らせる | ほかの人があなたを素材の担当にしたとき、知らせます。 |
> | 納品の段階を使う | 集めた数とは別に「倉庫に納めた数」を記録します。共有の倉庫を使わないチームはオフにできます。 |
> | ホイールの変更にCtrlを必要にする | オンにすると、Ctrlを押しながらのときだけ、マウスホイールで数が変わります(リストのスクロールで間違えて変えないため)。 |
> | HUD表示をする | ゲーム画面に、自分が集める素材の残りの枠(HUD)を表示します。場所は、設定の上の「HUDの位置を設定」で決めます。 |
> | 表示する行数 | 画面に出す残りの素材の、最大の行数です。 |
> | 材料の分解を開く | 選んでいる設計図の、元の材料の一覧(レシピから計算)を直接開きます。 |
> | 残りの素材の表示を切り替える | ゲーム画面の、残りの素材の表示を出したり消したりします。 |
> | 持っているアイテムを担当にする | 選んでいる設計図で、手に持っているアイテムを自分の担当にします(持っている数も取り込みます)。 |
> | 保管場所を世界に表示 | 選んでいる設計図の保管場所の範囲を、ゲーム内に色つきの枠で表示します。 |
> | 保管場所の角Aに印をつける | 見ているブロックを、保管場所の1つ目の角にします。 |
> | 保管場所の角Bに印をつける | 見ているブロックを、保管場所の反対側の角にします。 |
> | 使い方を開く | 使い方の画面を、いつでも開きます。 |
> | 保管場所の角の印を消す | 角AとBの印を消します(間違えて印をつけたときに使います)。 |
> | 作業カードを HUD に出す | 自分が担当で、済んでいない作業カードも、HUD に出します。 |
> | 現場を担当者の色で塗る | 選んでいる設計図の、まだ置いていないブロックを担当者の色で塗ります(担当なしは灰色)。違うブロックは赤い枠で囲みます。自分の近くだけです。 |
> | 現場を塗る範囲 | 自分から何ブロックまでを塗るか。 |
> | 置いた数を数えて共有する | 読み込まれているチャンクで、選んでいる設計図の正しく置いたブロックを数え、全員と共有します。 |
> | 現場の色の表示を切り替える | 現場を担当者の色で塗る表示を、出したり消したりします。 |
> | 向きや状態の違いも示す | 現場の色分けで、ブロックの種類は合っているのに、向き・上下・形などが違うブロックを橙の枠で囲みます。 |
> | 余計なブロックも示す | 現場の色分けで、設計図では空気なのに何か置いてあるブロックを紫の枠で囲みます(草や雪など、上から置ける物は除きます)。 |
> | 開けた容器を覚える | 開けたチェスト・樽・シュルカーボックス・ホッパーなどの中身を、サーバーごとに自分のパソコンに覚えます。ホットキー「覚えた容器から探す」で使います。 |
> | 覚えた容器から探す | 選んでいる設計図で足りない素材が入っている、覚えた容器(96 ブロック以内)を、1 分間、壁越しに水色で光らせます。もう一度押すと消えます。 |
> | 足りるだけ持っていたら知らせる | 選んでいる設計図の素材(自分の担当か、担当のいない物)を、残りの数以上持っているとき、1 回だけ知らせます。 |
> | 設計図のチャットを出す | 参加している(または選んでいる)設計図のチャットを、ゲームのチャット欄に出します。 |
> | いない間の動きを知らせる | 30 分以上いなかったあとに入ると、参加している設計図で、いない間に起きたことをまとめて知らせます。 |
> | 持ち物の横に足りない素材 | 持ち物の画面の横に、選んでいる設計図でまだ足りない素材(自分の担当が先)と、いま持っている数を出します。 |
> | HUD に揃う日の見込み | 選んでいる設計図が、直近 7 日の集まる速さのままだと何日に揃うかを、HUD に出します。 |
>
> </details>
<!-- FEATURES-JA:END -->

## 導入

| 場所 | 必要なもの |
|---|---|
| サーバー | Fabric Loader 0.14.21 以上、Fabric API 0.76.0 以上、**malilib**、**Syncmatica**、**本MOD**(Litematica は不要) |
| クライアント | 上に加えて、**Litematica**(verは下の表を見てください) |

**対応するver**(Minecraft のverごとに jar が別です。遊んでいるverに合う jar を使ってください):

| Minecraft | Litematica | malilib | jar |
|---|---|---|---|
| 1.16 | 1.16 用の dev build(確認: 0.0.0-dev.20200627.000333) | 0.10.0-dev.21(確認: 0.10.0-dev.21+beta.2) | `...-0.11.0+1.16.jar` |
| 1.16.1 | 1.16.1 用の dev build(確認: 0.0.0-dev.20200720.162317) | 0.10.0-dev.21(確認: 0.10.0-dev.21+arne.2) | `...-0.11.0+1.16.1.jar` |
| 1.16.2 | 1.16.2 用の dev build(確認: 0.0.0-dev.20200912.201012) | 0.10.0-dev.21(確認: 0.10.0-dev.21+arne.2) | `...-0.11.0+1.16.2.jar` |
| 1.16.3 | 1.16.3 用の dev build(確認: 0.0.0-dev.20200920.161640) | 0.10.0-dev.21(確認: 0.10.0-dev.21+arne.1) | `...-0.11.0+1.16.3.jar` |
| 1.16.4 | 1.16.4 用の dev build(確認: 0.0.0-dev.20210716.154721) | 0.10.0-dev.21(確認: 0.10.0-dev.21+arne.8) | `...-0.11.0+1.16.4.jar` |
| 1.16.5 | 1.16.5 用の dev build(確認: 0.0.0-dev.20210917.192300) | 0.10.0-dev.21(確認: 0.10.0-dev.21+arne.8) | `...-0.11.0+1.16.5.jar` |
| 1.17 | 1.17 用の dev build(確認: 0.0.0-dev.20210703.150412) | 0.10.0-dev.22(確認: 0.10.0-dev.22+beta.1) | `...-0.11.0+1.17.jar` |
| 1.17.1 | 0.9.x(確認: 0.9.0) | 0.10.x(確認: 0.10.0-dev.26) | `...-0.11.0+1.17.1.jar` |
| 1.18 | 0.9.x(確認: 0.9.1) | 0.10.x(確認: 0.10.0-dev.26) | `...-0.11.0+1.18.jar` |
| 1.18.1 | 0.10.x(確認: 0.10.4) | 0.11.x(確認: 0.11.8) | `...-0.11.0+1.18.1.jar` |
| 1.18.2 | 0.11.x(確認: 0.11.7) | 0.12.x(確認: 0.12.1) | `...-0.11.0+1.18.2.jar` |
| 1.19 | 0.12.x(確認: 0.12.2) | 0.13.x(確認: 0.13.0) | `...-0.11.0+1.19.jar` |
| 1.19.1 | 0.12.x(確認: 0.12.3) | 0.13.x(確認: 0.13.0) | `...-0.11.0+1.19.1.jar` |
| 1.19.2 | 0.12.x(確認: 0.12.7) | 0.13.x(確認: 0.13.0) | `...-0.11.0+1.19.2.jar` |
| 1.19.3 | 0.13.x(確認: 0.13.2) | 0.14.x(確認: 0.14.0) | `...-0.11.0+1.19.3.jar` |
| 1.19.4 | 0.14.2 以上 0.15.0 未満(確認: 0.14.7) | 0.15.2 以上 0.16.0 未満(確認: 0.15.4) | `...-0.11.0+1.19.4.jar` |
| 1.20.1 | 0.15.x(確認: 0.15.4) | 0.16.x(確認: 0.16.3) | `...-0.11.0+1.20.1.jar` |
| 1.20.2 | 0.16.x(確認: 0.16.1) | 0.17.x(確認: 0.17.0) | `...-0.11.0+1.20.2.jar` |
| 1.20.3 | 0.17.x(確認: 0.17.4) | 0.18.x(確認: 0.18.3) | `...-0.11.0+1.20.3.jar` |
| 1.20.4 | 0.17.x(確認: 0.17.4) | 0.18.x(確認: 0.18.3) | `...-0.11.0+1.20.4.jar` |
| 1.20.5 | 0.18.x(確認: 0.18.3) | 0.19.x(確認: 0.19.2) | `...-0.11.0+1.20.5.jar` |
| 1.20.6 | 0.18.x(確認: 0.18.3) | 0.19.x(確認: 0.19.2) | `...-0.11.0+1.20.6.jar` |
| 1.21 | 0.19.x(確認: 0.19.61) | 0.21.x(確認: 0.21.10) | `...-0.11.0+1.21.jar` |
| 1.21.1 | 0.19.x(確認: 0.19.61) | 0.21.x(確認: 0.21.10) | `...-0.11.0+1.21.1.jar` |
| 1.21.2 | 0.20.x(確認: 0.20.9) | 0.22.x(確認: 0.22.8) | `...-0.11.0+1.21.2.jar` |
| 1.21.3 | 0.20.x(確認: 0.20.9) | 0.22.x(確認: 0.22.8) | `...-0.11.0+1.21.3.jar` |
| 1.21.4 | 0.21.x(確認: 0.21.7) | 0.23.x(確認: 0.23.5) | `...-0.11.0+1.21.4.jar` |
| 1.21.5 | 0.22.x(確認: 0.22.5) | 0.24.x(確認: 0.24.3) | `...-0.11.0+1.21.5.jar` |
| 1.21.6 | 0.23.x(確認: 0.23.7) | 0.25.x(確認: 0.25.7) | `...-0.11.0+1.21.6.jar` |
| 1.21.7 | 0.23.x(確認: 0.23.7) | 0.25.x(確認: 0.25.7) | `...-0.11.0+1.21.7.jar` |
| 1.21.8 | 0.23.x(確認: 0.23.7) | 0.25.x(確認: 0.25.7) | `...-0.11.0+1.21.8.jar` |
| 1.21.9 | 0.24.x(確認: 0.24.9) | 0.26.x(確認: 0.26.8) | `...-0.11.0+1.21.9.jar` |
| 1.21.10 | 0.24.x(確認: 0.24.9) | 0.26.x(確認: 0.26.8) | `...-0.11.0+1.21.10.jar` |
| 1.21.11 | 0.26.x(確認: 0.26.16) | 0.27.x(確認: 0.27.20) | `...-0.11.0+1.21.11.jar` |
| 26.1 | 0.27.x(確認: 0.27.14) | 0.28.x(確認: 0.28.12) | `...-0.11.0+26.1.jar` |
| 26.1.1 | 0.27.x(確認: 0.27.14) | 0.28.x(確認: 0.28.12) | `...-0.11.0+26.1.1.jar` |
| 26.1.2 | 0.27.x(確認: 0.27.14) | 0.28.x(確認: 0.28.12) | `...-0.11.0+26.1.2.jar` |
| 26.2 | 0.28.x(確認: 0.28.8) | 0.29.x(確認: 0.29.6) | `...-0.11.0+26.2.jar` |
| 26.3 | 0.29.x(確認: 0.29.1) | 0.30.x(確認: 0.30.2) | `...-0.11.0+26.3.jar` |

Syncmatica はどのverでも可。Fabric API は 0.76.0 以上(1.19 と 1.19.1 は 0.58.0 以上、1.18 と 1.18.1 は 0.44.0 以上)。

1.20.x の Fabric API: 1.20.1 は 0.92.2 以上、1.20.2 は 0.91.6 以上、1.20.3 は 0.91.1 以上、1.20.4 は 0.97.2 以上、1.20.5 は 0.97.8 以上、1.20.6 は 0.100.8 以上。Minecraft 1.20.5 と 1.20.6 は Java 21 が必要です。Minecraft 1.20 そのものの jar はありません(Litematica に 1.20 用の build が無いため。1.20.1 を使ってください)。

1.16〜1.17.1、1.21 系、26.x の Fabric API: 1.16 は 0.13.1 以上、1.16.1 は 0.18.0 以上、1.16.2〜1.16.5 は **0.42.0 以上**(1.16.2〜1.16.4 でも、1.16.5 用の 0.42.0+1.16 を入れてください。その ver 用の Fabric API では動きません)、1.17 は 0.36.0 以上、1.17.1 は 0.46.1 以上、1.21 は 0.102.0 以上、1.21.1 は 0.116.17 以上、1.21.2 は 0.106.1 以上、1.21.3 は 0.114.1 以上、1.21.4 は 0.119.4 以上、1.21.5 は 0.128.2 以上、1.21.6 は 0.128.2 以上、1.21.7 は 0.129.0 以上、1.21.8 は 0.136.1 以上、1.21.9 は 0.134.1 以上、1.21.10 は 0.138.4 以上、1.21.11 は 0.141.6 以上、26.1・26.1.1・26.1.2 は 0.155.3 以上、26.2 は 0.161.0 以上、26.3 は 0.165.0 以上。Minecraft 1.16〜1.16.5 は **Java 17** で起動してください(ランチャーの初期設定の Java 8 では動きません)。1.17 と 1.17.1 は Java 16 以上、1.21〜1.21.11 は Java 21、26.1〜26.3 は **Java 25**。1.21 以降の Syncmatica(確認: 1.21〜1.21.5 は 0.3.14、1.21.6〜1.21.8 は 0.3.15、1.21.9 と 1.21.10 は 0.3.16、1.21.11 と 26.1〜26.3 は 0.3.20)には、**Fabric Permissions API** も入れてください(少なくともサーバーに)。1.16〜1.17 の Syncmatica は 0.3.8 で確認しました。1.17 の malilib は beta のみです。

- サーバーとクライアントの**両方**に、同じ jar を入れます。
- 担当管理を始めるには、設計図が **Syncmatica で共有**されている必要があります。共有されていれば、マテリアルリストを開くと自動で担当管理が始まります。
- 任意: Mod Menu(設定画面を開けます)。
- 設定画面は、Litematica のメインメニューからも開けます。

## 使い方

1. Syncmatica で設計図を共有して、Litematica でマテリアルリストを開きます。
2. 右上のボタン(「共有を開始」または「設計図: …」)で担当管理を始めます。
3. 各行の右側で、担当を決めます。画面上部の「ツール」から、一括割り当て・統計・履歴などを使います。

## サーバー管理者向け

初回の起動で `config/litematica_materialshare_server.json` が作られます。

| 項目 | 内容 |
|---|---|
| `maxProjects` | 同時に共有できる設計図の数(1〜64)。初期値は 64 |

データはサーバーのワールドに保存されます。MODを入れた全員が全プロジェクトを見られ、誰でも編集できます(操作は履歴に残ります)。

## ver ごとの違い

機能は、すべてのverで同じソースから作っています。verごとに違うのは、前提MODのverと Java です(上の「導入」の表を見てください)。

- Java: 1.16〜1.16.5 は **Java 17** で起動、1.17 と 1.17.1 は Java 16 以上、1.18〜1.20.4 は Java 17、1.20.5〜1.21.11 は **Java 21**、26.1〜26.3 は **Java 25**。
- 1.16 と 1.16.1 では、参加するときの「MODの ver が合っているか」の確認がありません(その ver の Fabric API に、参加の途中で通信する仕組みが無いため)。全員が同じ jar を使ってください。
- Minecraft 1.20 そのものの jar はありません(1.20.1 を使ってください)。
- 1.21.2 以降は、サーバーがレシピをプレイヤーに送りません。原材料の分解図は、マルチのサーバーでは空になることがあります(1人用と、LAN に公開した人では使えます)。
- 1.19.4 の jar だけ、名前に ver が付きません(`...-0.11.0+1.19.4.jar`)。
- 機能がverによって違うことが分かったときは、その機能の説明の中に「ver ごとの注意」を書きます。

## 互換性

Litematica / malilib の画面には mixin の `@Inject` だけで追加しており、他の mod の処理を上書きしません。Sodium、Sodium Extra、Reese's Sodium Options と一緒に動くことを確認しています。画面の大きさ(GUI 設定)を変えても、ボタンが重ならないように作っています。


---

<a id="english"></a>

# Litematica MaterialShare

**English** | [日本語](#litematica-materialshare)

> [!IMPORTANT]
> 💬 **Bug reports and suggestions are welcome on our Discord server**: **[Join here (https://discord.gg/42vyNVkdff)](https://discord.gg/42vyNVkdff)**

> [!NOTE]
> 🎬 **Overview video (7 min)**: [English](https://youtu.be/9dLOSU39rR4) · [日本語](https://youtu.be/CjAb168fg5U)
> See how it works on real game screens. Click an image to open it on YouTube.
>
> <a href="https://youtu.be/9dLOSU39rR4"><img src="docs/video-en.jpg" alt="Overview video (English)" width="360"></a>
> <a href="https://youtu.be/CjAb168fg5U"><img src="docs/video-ja.jpg" alt="Overview video (Japanese)" width="360"></a>

> [!TIP]
> Many features: press **Ctrl + F** to search for the one you want (for example "storage"), or use the "↓" links in the "Features" table below.

**An add-on for Litematica that shows who collects which material, and how much, to everybody on the server.**
(Fabric / Minecraft 1.16, 1.16.1, 1.16.2, 1.16.3, 1.16.4, 1.16.5, 1.17, 1.17.1, 1.18, 1.18.1, 1.18.2, 1.19, 1.19.1, 1.19.2, 1.19.3, 1.19.4, 1.20.1, 1.20.2, 1.20.3, 1.20.4, 1.20.5, 1.20.6, 1.21, 1.21.1, 1.21.2, 1.21.3, 1.21.4, 1.21.5, 1.21.6, 1.21.7, 1.21.8, 1.21.9, 1.21.10, 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3)

Building together, you keep asking "who takes the redstone?" and "how many oak logs are still missing?" in chat.
This add-on puts **who takes an item and how much they have collected** right into each row of Litematica's material list, the same for every player.

<!-- FEATURES-EN:START -->
## Features

| Feature | In short | Details |
|---|---|---|
| Getting started | What this add-on does and what you need | [↓](#f-en-start) |
| Sharing a schematic | Making a schematic, or parts of it, trackable by everybody | [↓](#f-en-share) |
| Taking items | The Take button and the + button | [↓](#f-en-claim) |
| Recording amounts | The wheel, clicks, and importing what you carry | [↓](#f-en-amounts) |
| Filtering rows | Mine, nobody, unfinished and more | [↓](#f-en-filter) |
| Splitting an item | Giving each person a target amount | [↓](#f-en-split) |
| Bulk assignment | Handing out everything nobody takes yet | [↓](#f-en-bulk) |
| Work plan | Share out what to craft, smelt, cut and find, as cards | [↓](#f-en-tasks) |
| The tools screen | Everything else, sorted into four tabs | [↓](#f-en-tools) |
| Save as PNG or Excel | Save the progress as pictures or a table | [↓](#f-en-export) |
| Pack into shulker boxes | See what is left as shulker boxes | [↓](#f-en-shulker) |
| Missing items | What is not collected yet, and what nobody takes | [↓](#f-en-missing) |
| Where to get items, and recipes | How to get items that cannot be crafted; missing items beside the inventory | [↓](#f-en-recipes) |
| My totals | Everything you still have to collect, added up | [↓](#f-en-totals) |
| Storage boxes | Registering chest areas; contents and who handed in | [↓](#f-en-storage) |
| Remembered containers and storage chests | Remember what containers hold and find missing items | [↓](#f-en-memory) |
| Zones (collect layer by layer) | Split the schematic by height and show only the chosen zone's items | [↓](#f-en-zone) |
| The site in the colours of the people | See the blocks not placed yet in the colour of who collects them | [↓](#f-en-site) |
| Stats and history | Who collected how much, and who did what | [↓](#f-en-stats) |
| Project chat | Talk with the people of one project; what happened while you were away | [↓](#f-en-chat) |
| Deadlines and idle assignments | Drop assignments that do not move; the expected day | [↓](#f-en-deadline) |
| 3D preview and teammates | See the schematic in 3D, and where your teammates are | [↓](#f-en-preview3d) |
| Replay the past | Watch the collected and placed counts change over time in the 3D preview | [↓](#f-en-replay) |
| Item settings | Priority, substitute notes, split and removal | [↓](#f-en-items) |
| Spare items | Telling the others about items you have too many of | [↓](#f-en-surplus) |
| Share with other projects | Fill what is missing with the spare items of another project | [↓](#f-en-trade) |
| Raw materials | Following the recipes down to the raw materials | [↓](#f-en-breakdown) |
| Archive, trash and copies | Tucking away, restoring, duplicating, renaming | [↓](#f-en-manage) |
| Settings and hotkeys | Making the display and the notices fit you | [↓](#f-en-settings) |
| Chat commands | A quick look from the chat | [↓](#f-en-commands) |
| For server owners | Installing, the config file, where the data lives | [↓](#f-en-server) |
| On a Paper server | Paper needs the relay plugin | [↓](#f-en-paper) |
| Progress on the web | See progress and assignments from a phone or browser | [↓](#f-en-web) |

## Feature details

Press an entry to open its explanation and pictures.

<a id="f-en-start"></a>

### Getting started

> <details>
> <summary><b>What this add-on does and what you need</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/list.png" width="640" alt="Getting started (list)">
>
> - Litematica MaterialShare shows, in every row of Litematica's material list, who takes which material and how much they have collected, the same for everybody on the server.
> - Put the same jar on the server and on every client. Clients also need Litematica, malilib and Syncmatica.
> - Share the schematic with Syncmatica and open its material list in Litematica: a column with the assignments appears at the right of every row. The button at the top right ("Start sharing" or "Schematic: ...") starts the tracking.
> - You can open this guide at any time from Litematica's main menu ("How to use"), from the material list under Tools > View > "How to use", or with a hotkey from the settings.
> - Every action is kept in the history, and the buttons never overlap, even on a small screen.
>
> </details>

<a id="f-en-share"></a>

### Sharing a schematic

> <details>
> <summary><b>Making a schematic, or parts of it, trackable by everybody</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/project.png" width="640" alt="Sharing a schematic (project)">
>
> - The button at the top right of the material list opens the schematic screen. There you share the whole schematic, or some of its parts (sub-regions).
> - Tick the parts and press "Share chosen parts", or press "Share all parts not shared yet". A shared part is named "schematic name / part name" and has its own assignments.
> - A shared schematic can be tucked away with "Archive" or put in the trash with "Delete" (both can be undone later).
> - When two schematics have the same name, tell them apart with "Share as..." in the tools. You can also write a note (chest coordinates and so on) that everybody sees.
>
> </details>

<a id="f-en-claim"></a>

### Taking items

> <details>
> <summary><b>The Take button and the + button</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/list.png" width="640" alt="Taking items (list)">
>
> - A column with the assignments appears at the right of every row. "Take" makes the item yours (press again to "Drop" it).
> - "+" assigns somebody else. Offline players can be found by part of their name; if somebody is not listed, type the exact name and it is looked up.
> - When a row has more people than fit, the rest shows as "+number". "≡" opens everybody who takes the item, and you can remove people one by one.
> - The ★ at the left of a row means "collect this first"; click it to set or clear it. When somebody assigns you to an item or takes you off one, a notice appears in the corner of the screen.
>
> </details>

<a id="f-en-amounts"></a>

### Recording amounts

> <details>
> <summary><b>The wheel, clicks, and importing what you carry</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/list.png" width="640" alt="Recording amounts (list)">
>
> - Turn the mouse wheel over a name to change the collected amount (Shift for bigger steps; a setting can require Ctrl so that scrolling never changes a number by accident).
> - Left click a name to type a number ("3s" means 3 stacks). Shift + left click imports what you carry. Right click takes you off the item.
> - Ctrl + click opens the details of the item (split and hand-in). When the needed amount is reached the row turns green and says "Done!".
> - With "Update my collected counts automatically" turned on in the settings, your counts follow what you carry even while no screen is open (they never go down).
>
> </details>

<a id="f-en-filter"></a>

### Filtering rows

> <details>
> <summary><b>Mine, nobody, unfinished and more</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/list.png" width="640" alt="Filtering rows (list)">
>
> - Every press of the filter button above the material list changes the rows shown: All / Mine / Unclaimed / Incomplete / Priority / Others' / Needs people / One person.
> - "One person" opens a picker, and then only the rows that person takes are shown.
> - A hotkey in the settings does the same.
>
> </details>

<a id="f-en-split"></a>

### Splitting an item

> <details>
> <summary><b>Giving each person a target amount</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/split.png" width="640" alt="Splitting an item (split)">
>
> - In the item details (Ctrl + click, or "Item settings" in the tools) you can give each person who takes the item a target amount.
> - "Split evenly" shares it equally among the people. "Add player" adds somebody, and "Rest for me" makes the unassigned amount your target. "Remove" takes one person off.
> - The mouse wheel changes the amount of the person under it (Shift for bigger steps). Targets can be typed like "3s" (3 stacks).
> - How much of what was collected has gone into the storage can be recorded separately as "handed in".
>
> </details>

<a id="f-en-bulk"></a>

### Bulk assignment

> <details>
> <summary><b>Handing out everything nobody takes yet</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/bulk.png" width="640" alt="Bulk assignment (bulk)">
>
> - "Bulk assign" in the tools hands out every item nobody takes yet to the people you pick, balanced by amount and by kind. Items that already have somebody stay as they are.
> - You can also take all of them yourself. To start over, use "Reset all assignments" or "Reset one person's assignments" in the tools (they ask first).
> - Undo in the material list (also available as a hotkey) takes back your last action.
>
> </details>

<a id="f-en-tasks"></a>

### Work plan

> <details>
> <summary><b>Share out what to craft, smelt, cut and find, as cards</b></summary>
>
>
> - "Work plan" in the [Assign] tab of the tools works back from the missing items and makes work cards: what to make, where, and how many. Missing means the needed amount less what was collected and less what lies in the storage (beyond what was handed in).
> - There are four kinds, in the order of the work: Find (raw materials), Smelt (furnace; the coal needed is shown too, one coal smelts 8), Cut (stonecutter) and Craft (crafting table). A card shows what it makes and how many, the ingredients, who does it and its state (to do, doing, done).
> - [Make the plan again] works the cards out again from what is missing now. Cards for the same thing keep their player and state; only the amounts change (nothing changes by itself when counts change). Things in the storage that the schematic does not need (stone, for example) are used up as ingredients first.
> - [I'll do it] makes a card yours, [Drop] gives it back, [Choose...] gives it to someone else. [Start] and [Done] move it on, [Back to to do] moves it back. [Only mine: off] switches to your own cards. The cards are kept on the server and everybody sees the same (up to 300 per schematic).
> - The HUD shows up to three of your cards that are not done (turn this off with "Show my work cards in the HUD" in the settings).
>
> </details>

<a id="f-en-tools"></a>

### The tools screen

> <details>
> <summary><b>Everything else, sorted into four tabs</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/tools0.png" width="640" alt="The tools screen (tools0)">
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/tools1.png" width="640" alt="The tools screen (tools1)">
>
> - "Tools" in the material list holds the features in four tabs.
> - [Assign] bulk assign, work plan, resets, take what I carry, import carried, hand in, item settings.
> - [View] my totals, missing items, stats, history, recent activity, spare items, share with other projects, storage boxes, zones, 3D preview, raw materials, my assignments, how to use.
> - [Copy] copy the progress as text, copy for Discord, copy the unassigned items as a call for help, for Discord (all, in parts), save as CSV, back up the schematic. The CSV goes to materialshare/exports in the game folder and the backup to materialshare/backups, named with the date; the chat says where.
> - [Manage] note, update from schematic, duplicate, rename, archive, trash, share as..., settings.
> - "3D preview" shows the schematic in 3D. Drag to turn it, use the wheel to zoom. The buttons at the top right switch between "As built", "Progress" (missing items see-through blue), "Owners" (the colour of who collects it) and "One item" (only the chosen item lights up). The "Zone" button shows only the layers of a zone, the height slider hides the top layers so you can look inside. Big schematics stay smooth: far parts are drawn coarser.
> - The new features have pages of their own: Save as PNG or Excel, Pack into shulker boxes, Remembered containers and storage chests, Project chat, Deadlines and idle assignments, 3D preview and teammates, and Where to get items, and recipes. The site colours show a wrong direction or state in orange and extra blocks in purple (settings Outline blocks in the wrong state and Outline extra blocks).
>
> </details>

<a id="f-en-export"></a>

### Save as PNG or Excel

> <details>
> <summary><b>Save the progress as pictures or a table</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/export_png.png" width="640" alt="Save as PNG or Excel (export_png)">
>
> - Save as pictures (PNG) in the Copy tab of the tools saves the progress bar and a table of every item (icon, needed, collected, left, who) as pictures. You can paste them into Discord as they are. Many items make several pictures.
> - Save as Excel saves the needed, collected and left counts, the state (collecting / done / nobody) and who of every item, and the totals per person, as an Excel table (.xlsx). Google Sheets opens it too.
> - Both go to materialshare/exports in the game folder, named after the schematic and the time; the chat says where.
>
> </details>

<a id="f-en-shulker"></a>

### Pack into shulker boxes

> <details>
> <summary><b>See what is left as shulker boxes</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/shulker.png" width="640" alt="Pack into shulker boxes (shulker)">
>
> - Pack into shulker boxes in the View tab of the tools lists what is left, the most first, packed into shulker boxes of 27 slots: one stack per slot, the rest goes on in the next box.
> - The button at the top left switches between My items (what is left of yours) and Everything missing (all the project still needs).
> - Items of half a box (13.5 stacks) or more also show how many shulker boxes they fill in the material list and in the list of raw materials.
>
> </details>

<a id="f-en-missing"></a>

### Missing items

> <details>
> <summary><b>What is not collected yet, and what nobody takes</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/missing.png" width="640" alt="Missing items (missing)">
>
> - "Missing items" in the tools lists what is not collected yet: the items nobody takes come first, then the biggest gaps.
> - "Take it" makes an item yours right there, and "Details" opens its screen. A red "!" after a name marks somebody who has not done anything for 3 days or more.
> - Narrow the list down with the search box above.
>
> </details>

<a id="f-en-recipes"></a>

### Where to get items, and recipes

> <details>
> <summary><b>How to get items that cannot be crafted; missing items beside the inventory</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/detail.png" width="640" alt="Where to get items, and recipes (detail)">
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/strip.png" width="640" alt="Where to get items, and recipes (strip)">
>
> - The item details show where to get items that have no recipe (mined, traded, dropped by mobs and so on). The breakdown shows it too.
> - With REI, EMI or JEI installed, the item details, the breakdown and the missing items have Show recipe, which opens that mod's recipe screen. Without one, the button cannot be pressed.
> - The survival inventory shows a strip titled Missing at its right: what is left of your items and of the items nobody collects in the selected schematic, and how many you carry (setting Missing items beside the inventory).
> - In the breakdown, Leave out takes an item out, ×N copies sets how many copies you build, and Ingredient choice picks what to use for tag ingredients (any planks and so on).
>
> </details>

<a id="f-en-totals"></a>

### My totals

> <details>
> <summary><b>Everything you still have to collect, added up</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/totals.png" width="640" alt="My totals (totals)">
>
> - "My totals" in the tools adds up what you still have to collect over all schematics, per material, so you know what to bring back from one trip to the mine.
> - "My assignments" shows your assignments schematic by schematic (priority ★ items first).
> - What you still have to collect is also shown at the bottom right of the game screen (it can be turned off, dragged to any place with "Set the HUD place" in the settings, and shortened). Each material shows collected/needed, what you handed in, what lies in the storage, and how many are left.
>
> </details>

<a id="f-en-storage"></a>

### Storage boxes

> <details>
> <summary><b>Registering chest areas; contents and who handed in</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/storage_chat.png" width="640" alt="Storage boxes (storage_chat)">
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/storage.png" width="640" alt="Storage boxes (storage)">
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/stock.png" width="640" alt="Storage boxes (stock)">
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/storage_world.png" width="640" alt="Storage boxes (storage_world)">
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/find.png" width="640" alt="Storage boxes (find)">
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/take.png" width="640" alt="Storage boxes (take)">
>
> - You can tell the project where its chests are. Up to 16 areas can be registered, and they need not touch.
> 1. Look at one corner of the area and press the "Mark storage corner A" key, then look at the opposite corner and press the "B" key (set the keys under Hotkeys in the settings).
> 2. Once both corners are marked, a chat line "[Click here to register the storage box]" appears. Click it to open the registration screen, press [Register marked corners] and give the area a name (the same screen is under Tools > [View] > "Storage boxes"). If you marked a corner by mistake, clear the marks with [Clear marks] on that screen, with the hotkey, or with /materialshare storage clear; registering clears them automatically.
> - The registered areas are drawn in the world as coloured boxes. Only the areas of the selected schematic are drawn, and they switch when you select another schematic (this can be turned off in the settings).
> - Chests that already hold materials when they are put into an area are counted too. What lies inside shulker boxes is counted as well, and [What is inside] also writes the amount as stacks, for example "Stone ×200 (3 stacks + 8)".
> - When you put an item you are assigned to into a chest inside an area, it is recorded as "handed in" while the chest is open, and taking it out lowers it again. A shulker box put in counts by its contents. The list in the corner of the screen and the "stored N" in each row of the material list follow at once. Moves that no player makes, such as hoppers, only change the contents count.
> - Finding a material: in the material list, click the total of an item that lies in the storage (where "stored N" shows). The chests that hold it light up in gold through walls, and the distance to the nearest one shows above the hotbar; click again to stop. When you open a chest inside a storage box, [Take what I need] shows above it: it moves into your inventory what the schematic still misses in the world, minus what you carry (only the chosen zone's items when a zone is chosen).
> - The blocks that count are chests, trapped chests, barrels, shulker boxes, hoppers, droppers, dispensers, brewing stands, lecterns (the book on them) and jukeboxes (the disc inside). Enchanting tables and cauldrons are not counted because they hold no items. Ender chests hold a player's items, not a place's, so they are not part of a box. Instead, what lies in your own ender chest (shulker boxes inside included) counts as what you have: the tooltip of an item's row shows "In your ender chest: N", and it is added to the automatic collected counts and to [Take what I carry] (turn it off with the setting "Count my ender chest too").
>
> </details>

<a id="f-en-memory"></a>

### Remembered containers and storage chests

> <details>
> <summary><b>Remember what containers hold and find missing items</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/memory.png" width="640" alt="Remembered containers and storage chests (memory)">
>
> - When you open a chest, barrel, shulker box, hopper and so on, its contents are remembered on your own computer (per server; nothing is sent to others). It is what it held when you last opened it, so it may differ now.
> - The hotkey Find missing items in remembered containers lights up, through walls, the remembered containers within 96 blocks that hold items the selected schematic still misses. Press it again to clear them.
> - Remembered containers in the View tab of the tools lists them and finds them by item name. Forget removes one, Forget all removes all of this server. The setting Remember opened containers turns it off.
> - A chest inside a storage area shows Set contents and Put all in. Set contents shares the items that are in the chest now as what goes into this chest. Put all in moves every such item from your inventory into the chest. Clear undoes it.
>
> </details>

<a id="f-en-zone"></a>

### Zones (collect layer by layer)

> <details>
> <summary><b>Split the schematic by height and show only the chosen zone's items</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/zone.png" width="640" alt="Zones (collect layer by layer) (zone)">
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/zone_list.png" width="640" alt="Zones (collect layer by layer) (zone_list)">
>
> - Split a big schematic by height (layers) and collect it bit by bit, for example "tonight only the base, layers 1 to 10".
> 1. In the material list of a placed schematic, open [Tools], press [Zones (0)] on the "View" tab, then press [Add a zone].
> 2. Enter the layers and a name, for example "1-10 Base". Layer 1 is the bottom of the schematic (the height where it is placed does not matter). What those layers need is counted from the schematic and shared with everybody on the server.
> 3. Press [Choose] on a zone: the material list and the HUD (remaining items) then show only what that zone needs. The HUD title shows the zone's name and progress, and an item's tooltip shows "Zone \"Base\": collected/needed". Which zone you choose is only for you. [Show everything] goes back to the whole schematic.
> - Assignments and collected counts are not split by zone; they stay one for the whole schematic. A zone's progress adds up, per item, what is collected (up to what the zone needs). A schematic can have up to 16 zones; [Remove] removes one for everybody.
>
> </details>

<a id="f-en-site"></a>

### The site in the colours of the people

> <details>
> <summary><b>See the blocks not placed yet in the colour of who collects them</b></summary>
>
>
> - On the building site, the blocks that are not placed yet are painted lightly in the colour of who collects the item, so you see whose part is behind. Items several people collect get a pattern as big as their shares, items nobody collects are grey. Where a wrong block stands, a red outline shows. Placed blocks are not painted.
> - The placement selected in Litematica (with rendering on) is compared with the world, a little at a time, in the loaded chunks only. Turn it on with the setting "Paint the site in the colours of the people" (off at first) or the hotkey "Toggle the site colours". It paints up to "Site distance" blocks around you (48 at first).
> - The correctly placed blocks are counted per item and shared with everybody through the server (setting "Count and share the placed blocks", on at first). The HUD title shows "placed …%", the web page the placed count. A number is what the last person who counted that chunk saw.
>
> </details>

<a id="f-en-stats"></a>

### Stats and history

> <details>
> <summary><b>Who collected how much, and who did what</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/stats.png" width="640" alt="Stats and history (stats)">
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/history.png" width="640" alt="Stats and history (history)">
>
> - "Stats" lists who collected how much, most first (somebody who has been away for 3 days or more is marked "not active for N days").
> - "History" is the record of who did what and when. The search box narrows it down by item name, kind of action or player.
> - "Recent activity" shows the latest changes of every schematic, newest first.
> - A notice appears in the corner when materials or a whole schematic are complete (a setting also writes it into the chat).
>
> </details>

<a id="f-en-chat"></a>

### Project chat

> <details>
> <summary><b>Talk with the people of one project; what happened while you were away</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/chat.png" width="640" alt="Project chat (chat)">
>
> - Chat in the View tab of the tools is a chat only the people of that project (or who have it selected) see. Write sends a message. The last 100 are kept.
> - In the game, /msc <text> sends to the selected project. Messages also show in the game chat (setting Show the project chat).
> - When you come back after 30 minutes or more, a summary of what happened while you were away (how many people did something, how many items came in, completed items, completion, your work cards and what is left for you) shows in the corner and in the chat (setting Show what happened while I was away).
> - When you carry at least what is left of one of your items (or one nobody collects), you are told once (setting Tell me when I carry enough).
>
> </details>

<a id="f-en-deadline"></a>

### Deadlines and idle assignments

> <details>
> <summary><b>Drop assignments that do not move; the expected day</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/deadline.png" width="640" alt="Deadlines and idle assignments (deadline)">
>
> - Deadlines in the item details sets a deadline for each person who collects the item. +1 day and +7 days move it later, No deadline removes it. When it has passed and the person has collected nothing, the server drops the assignment (it checks every minute). Anyone who collected some keeps it.
> - Drop idle in the Manage tab of the tools drops the assignments of people who did nothing for some days, only for items they collected none of. Each press goes: off, 1, 3, 7, 14, 30 days, the server's setting. The history keeps what was dropped.
> - From the pace of the last 7 days, an expected day of completion is shown in /materialshare progress, on the web page and in the HUD (setting Expected day in the HUD). It needs some days of records first.
>
> </details>

<a id="f-en-preview3d"></a>

### 3D preview and teammates

> <details>
> <summary><b>See the schematic in 3D, and where your teammates are</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/p3d.png" width="640" alt="3D preview and teammates (p3d)">
>
> - 3D preview in the View tab of the tools shows the schematic in 3D. Drag to turn it, use the wheel to zoom. The buttons at the top right switch between As built, Progress, Owners and One item. The height slider hides the upper layers so you can look inside.
> - While it is open, the places of your teammates in the same world (with the mod) come in every second: their faces and names show where they stand, at the right place on the model even when the schematic is placed turned or mirrored.
> - For Replay at the top left, see the page Replay the past.
>
> ⚠️ **Note for some versions**: The 3D preview (and the replay) works on Minecraft 1.16 to 1.21.4. It is not available on 1.21.5 to 1.21.11 and 26.1 to 26.3 (the [3D preview] button is grey). Why: the 3D preview draws the schematic itself with Minecraft's rendering system (OpenGL buffers and shaders). 1.21.5 replaced that system with a new one (pipelines and render passes), and 26.x changed how screens are drawn and the rendering behind them again (built to also run on Vulkan). The drawing has to be rewritten for the new system, which is not done yet. Running the old code could crash the game, so the button is grey (the rewrite is planned for a later version).
>
> </details>

<a id="f-en-replay"></a>

### Replay the past

> <details>
> <summary><b>Watch the collected and placed counts change over time in the 3D preview</b></summary>
>
>
> - In [3D preview] on the "View" tab of [Tools], press [Replay] at the top left to watch the progress of the project over time.
> - Move the knob below the model to see a moment. [Play] moves time on, [Stop] stops it. The button to its right sets the speed ("Whole in 10 s" at first, or a time per second such as "×1 hour/s"). When the screen opens and after playing to the end, the knob stays at "now". The white marks above the knob show when something changed.
> - Blocks show placed pieces in their own colours, collected but not placed ones in teal, and the rest see-through (as shares of each item). On the right you see the collected and placed shares at that time and a bar for what each person had collected.
> - The server writes down the collected and placed counts (the latter counted by "The site in the colours of the people") once a second, only when they change. Up to 20,000 points per project; older than a day they are thinned to one per hour, older than 30 days to one per day. The time before this feature is filled in roughly from the collected counts in the history. There is no video export (use F2 screenshots or a screen recorder).
>
> </details>

<a id="f-en-items"></a>

### Item settings

> <details>
> <summary><b>Priority, substitute notes, split and removal</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/iteminfo.png" width="640" alt="Item settings (iteminfo)">
>
> - "Item settings" in the tools sets a priority mark (★) and a substitute note per item. Everybody sees them. Priority items get a ★ in the list and lead the progress copy.
> - "Details" opens the split and hand-in screens. Items can be deleted, and deleted items come back with their assignments and counts from "Deleted items".
> - When the schematic changed, "Update from schematic" in the tools adds new items and adjusts the required amounts (items no longer needed are kept).
>
> </details>

<a id="f-en-surplus"></a>

### Spare items

> <details>
> <summary><b>Telling the others about items you have too many of</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/surplus.png" width="640" alt="Spare items (surplus)">
>
> - "Spare items" in the tools is a place to tell the others about items you have too many of. Pick them from your inventory with [Offer spare] and enter how many you give away (0 takes the offer back).
> - Whoever wants some presses [Take], and that many are subtracted from the offer. The items themselves are handed over in the game. Items the schematic needs are marked.
>
> </details>

<a id="f-en-trade"></a>

### Share with other projects

> <details>
> <summary><b>Fill what is missing with the spare items of another project</b></summary>
>
>
> - Projects that go on at the same time on a server can pass materials to each other. Open "Share with other projects" in the [View] tab of the tools: it lists, among the projects you take part in, every item that one project has to spare and another one still misses (projects you do not take part in and archived ones are left out).
> - Spare items are of two kinds: what players offered in "Spare items" (with the face of who offered it), and what the storage holds beyond what the project needs (everything the schematic does not use). What is missing is the needed amount, less what was collected, less what lies in the storage (beyond what was handed in). What the project you have open misses comes first.
> - Press [Take] and enter how many: they are added to your collected count in the project that misses them (you are assigned to the item if you were not). They are taken off the offer; pieces from a storage are marked as promised and are not offered again until they leave the chests. Both projects' histories show it. Carry the items over in the game. [Refresh] works the matches out again.
>
> </details>

<a id="f-en-breakdown"></a>

### Raw materials

> <details>
> <summary><b>Following the recipes down to the raw materials</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/breakdown.png" width="640" alt="Raw materials (breakdown)">
>
> - "Raw materials" in the tools follows the crafting recipes and works out the raw materials needed. A colour-coded map shows schematic > crafted items > intermediate items > raw materials.
> - Switch between "remaining" and "everything", or open the plain list of raw materials. Things that are smelted or found stop the chain. A hotkey opens it directly.
>
> ⚠️ **Note for some versions**: From Minecraft 1.21.2 on, the server no longer sends the recipes to the players. The breakdown works in single player and for the player who opened the world to LAN, but may stay empty on a multiplayer server.
>
> </details>

<a id="f-en-manage"></a>

### Archive, trash and copies

> <details>
> <summary><b>Tucking away, restoring, duplicating, renaming</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/trash.png" width="640" alt="Archive, trash and copies (trash)">
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/tools3.png" width="640" alt="Archive, trash and copies (tools3)">
>
> - A finished schematic can be tucked away with "Move to archive" (nothing is lost, and it can be brought back). A deleted schematic goes to the "Trash", where you can restore it or delete it for good.
> - "Duplicate" makes a new schematic with the same items (keeping the people, or items only). "Rename" changes the ◯◯ of "schematic name / ◯◯".
> - Each of these is recorded in the history.
>
> </details>

<a id="f-en-settings"></a>

### Settings and hotkeys

> <details>
> <summary><b>Making the display and the notices fit you</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/config.png" width="640" alt="Settings and hotkeys (config)">
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/hudplace.png" width="640" alt="Settings and hotkeys (hudplace)">
>
> - The settings open from "MaterialShare settings" in Litematica's main menu, from [Settings] on the schematic screen, and from Mod Menu.
> - You can change the assignment column and faces, tooltips, completion and assignment notices, the wheel steps, whether the hand-in step is used, the HUD (remaining items) and its place, whether your work cards show in the HUD, the storage boxes in the world, whether your ender chest is counted, and more.
> - The screens also work with the keyboard: Tab / Shift+Tab go through the buttons and text boxes, the arrow keys move to the next button, Enter or Space presses it.
> - The "Hotkeys" tab sets keys for the settings screen, the schematic screen, raw materials, toggling the column, toggling the corner list, taking the item you hold, undo, cycling the filter, storage corners A and B, clearing the corner marks, and this guide.
> - The site colours, how far they reach and whether the placed blocks are counted and shared are set here too (there is also the hotkey "Toggle the site colours").
> - New settings: Tell me when I carry enough, Show the project chat, Show what happened while I was away, Missing items beside the inventory, Expected day in the HUD, Remember opened containers, Outline blocks in the wrong state and Outline extra blocks. New hotkey: Find missing items in remembered containers.
>
> </details>

<a id="f-en-commands"></a>

### Chat commands

> <details>
> <summary><b>A quick look from the chat</b></summary>
>
>
> - `/materialshare help` — the list of commands
> - `/materialshare progress` — how far the selected schematic is
> - `/materialshare mine` — your unfinished assignments
> - `/materialshare surplus` — the spare items offered
> - `/materialshare storage` — opens the storage boxes screen
> - `/materialshare storage clear` — clears the corner marks
> - `/materialshare projects` — the shared schematics and how far they are
> - `/materialshare select <name>` — picks a schematic
> - `/materialshare web` — your private link to the progress web page
> - `/materialshare web reset` — makes a new link
> - The commands are for a quick look. Everything else is done in the material list screen.
> - `/materialshare chat <text>` — writes to the selected project's chat (without text: opens it; /msc works too)
>
> </details>

<a id="f-en-server"></a>

### For server owners

> <details>
> <summary><b>Installing, the config file, where the data lives</b></summary>
>
>
> - The server needs this mod, Fabric API, malilib and Syncmatica (Litematica is not needed). Every client needs the same version of the jar; when the versions differ, the reason is shown when joining.
> - config/litematica_materialshare_server.json is created on the first start. "maxProjects" sets how many schematics can be shared at once (1-64).
> - The data is stored in the world. Everybody with the mod sees all projects and can edit them (every action is in the history). The contents of storage chests are counted only where the server has the chunks loaded.
> - The "web" part of the settings file turns on a read-only progress page for browsers (off by default; see "Progress on the web").
>
> </details>

<a id="f-en-paper"></a>

### On a Paper server

> <details>
> <summary><b>Paper needs the relay plugin</b></summary>
>
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/paper_tools.png" width="640" alt="On a Paper server (paper_tools)">
> <img src="src/main/resources/assets/litematica_materialshare/textures/gui/help/en/paper_chat.png" width="640" alt="On a Paper server (paper_chat)">
>
> - A Paper server gets the relay plugin for Paper (litematica-materialshare-paper-<version>.jar) in plugins instead of the mod. The players keep the mod.
> - What works: sharing schematics, assignments, counts, history, spare items, work cards, chat, the trash, the archive, the expected day, dropping idle assignments and deadlines, and teammates in the 3D preview.
> - What does not (it needs to read the world): storage, placed counts, site colours, zones, trades between projects, the web page, Discord, storage chest contents and replay. When you join, the chat says so, and those buttons of the tools are grey (cannot be pressed).
> - The data is kept in plugins/MaterialShare/data.bin. A player with a version that does not match is sent away right after joining, with the reason.
>
> </details>

<a id="f-en-web"></a>

### Progress on the web

> <details>
> <summary><b>See progress and assignments from a phone or browser</b></summary>
>
>
> - You can see the progress in a browser, outside the game (read only: nothing can be changed there). It works only when the server owner turned it on.
> - Type /materialshare web in the chat to get your private link. Click it to open it in the browser. To look on a phone, send the link to the phone and open it there.
> - What you see: the schematics you take part in, the progress of each and of its zones, the needed, collected and assigned counts of every item, the missing items, and the stats per player. It refreshes every 30 seconds. An operator's link shows every schematic. Item names are in the server's language (usually English).
> - Do not give your link to others. If you did, make a new one with /materialshare web reset; the old link stops working.
> - For the server owner: in config/litematica_materialshare_server.json, set enabled to true under "web". port is the port to listen on (8790 by default); bind 127.0.0.1 means only the server's computer, 0.0.0.0 means other devices on the network too. There is no HTTPS: to open it to the internet, put a reverse proxy with HTTPS in front of it.
>
> </details>

### All settings and hotkeys

> <details>
> <summary><b>All settings and hotkeys</b></summary>
>
> | Name | What it does |
> |---|---|
> | Show the assignment column | Shows the assignment column to the right of every material list row. |
> | Show faces | Shows the skin face next to each assignee's name. |
> | Show tooltips | Shows an explanation when the cursor is over a button or an assignee. |
> | Highlight finished rows | Highlights rows whose required amount is collected in light green. |
> | Play click sounds | Plays a click sound when you press the assignment buttons. |
> | Select the same-named schematic automatically | Selects the schematic named like the schematic when you open its material list. |
> | Notify when done | Shows a notice in the corner of the screen when materials or the whole schematic are complete. |
> | Update my collected counts automatically | Raises your collected counts to what you carry, even while no screen is open (never lowers them). |
> | Count my ender chest too | Also counts what lies in your ender chest (shulker boxes inside included) as what you have: in the tooltips, the automatic collected counts and [Take what I carry]. |
> | Wheel step | Amount changed per wheel step over an assignee. |
> | Wheel step with Shift | Amount changed per wheel step with Shift held (64 = one stack). |
> | Open the settings screen | Opens this settings screen. |
> | Open the schematic screen | Opens the schematic screen while the material list is open. |
> | Toggle the assignment column | Toggles "Show the assignment column". |
> | Undo last action | Undoes your last action while the material list is open. |
> | Cycle the row filter | Cycles the shown rows (All / Mine / Unclaimed / Incomplete) while the material list is open. |
> | Confirm before removing an assignee | Shows a confirmation dialog before taking someone off an item. |
> | Also notify in chat | Writes the completion notices into the chat as well as in the corner of the screen. |
> | Only notify about my own | When on, only tells about materials you are assigned to and schematics you take part in. |
> | Show counts as stacks too | Also shows the needed amount as "10 stacks + 60" in the tooltips. |
> | Notify when somebody assigns me | Tells you when somebody else makes you a claimant of an item. |
> | Use the handed-in step | Records how much went into the shared storage, apart from what was collected. Teams without a storage can turn it off. |
> | Wheel needs Ctrl | When on, the mouse wheel changes a count only while Ctrl is held (so scrolling the list never changes one by accident). |
> | Show the HUD | Shows a box with the items you still have to collect on the game screen. Its place is set with "Set the HUD place" at the top of the settings. |
> | Lines on screen | How many items the on-screen list shows at most. |
> | Open the raw materials | Opens the raw materials of the selected schematic (worked out from the recipes). |
> | Toggle the on-screen list | Shows or hides the list of remaining items on the game screen. |
> | Take the item I am holding | Makes the item in your main hand yours in the selected schematic (and imports how many you carry). |
> | Show the storage boxes in the world | Draws the storage boxes of the selected schematic in the world, each in its own colour. |
> | Mark storage corner A | Marks the first corner of a storage box at the block you look at. |
> | Mark storage corner B | Marks the opposite corner of a storage box at the block you look at. |
> | Open the how-to | Opens the how-to screen at any time. |
> | Clear the storage corner marks | Takes away the marks of corners A and B (for a corner marked by mistake). |
> | Show my work cards in the HUD | Also shows the cards of the work plan that are yours and not done yet in the HUD. |
> | Paint the site in the colours of the people | Paints the blocks of the selected schematic that are not placed yet in the colour of who collects the item (grey: nobody), and outlines wrong blocks in red. Only near you. |
> | Site distance | How far from you the site is painted (in blocks). |
> | Count and share the placed blocks | Counts the correctly placed blocks of the selected schematic in the loaded chunks and shares the numbers with everybody. |
> | Toggle the site colours | Shows or hides the colours of the people on the site. |
> | Outline blocks in the wrong state | On the painted site, outlines in orange the right blocks that face the wrong way or are in the wrong state (half, shape...). |
> | Outline extra blocks | On the painted site, outlines in purple the blocks that stand where the schematic has air (grass, snow and the like are left out). |
> | Remember opened containers | Remembers what the containers you open hold (chests, barrels, shulker boxes, hoppers...), per server, on your own computer. Used by the hotkey "Find missing items in remembered containers". |
> | Find missing items in remembered containers | Lights up in light blue, for a minute and through walls, the remembered containers within 96 blocks that hold items the selected schematic still misses. Press again to clear. |
> | Tell me when I carry enough | Tells you once when you carry at least what is left of an item of the selected schematic (yours, or one nobody collects). |
> | Show the project chat | Shows the chat messages of the projects you take part in (or have selected) in the game chat. |
> | Show what happened while I was away | When you come back after 30 minutes or more, shows what happened in your projects while you were away. |
> | Missing items beside the inventory | Beside the inventory, lists what is still missing of the selected schematic (yours first) and how many you carry. |
> | Expected day in the HUD | Shows in the HUD the day the selected schematic is expected to be complete, at the pace of the last 7 days. |
>
> </details>
<!-- FEATURES-EN:END -->

## Installation

| Where | What you need |
|---|---|
| Server | Fabric Loader 0.14.21+, Fabric API 0.76.0+, **malilib**, **Syncmatica**, **this mod** (Litematica is not needed) |
| Client | The same, plus **Litematica** (versions: see the table below) |

**Supported versions** (one jar per Minecraft version; use the jar that matches your game):

| Minecraft | Litematica | malilib | Jar |
|---|---|---|---|
| 1.16 | the dev build for 1.16 (tested: 0.0.0-dev.20200627.000333) | 0.10.0-dev.21 (tested: 0.10.0-dev.21+beta.2) | `...-0.11.0+1.16.jar` |
| 1.16.1 | the dev build for 1.16.1 (tested: 0.0.0-dev.20200720.162317) | 0.10.0-dev.21 (tested: 0.10.0-dev.21+arne.2) | `...-0.11.0+1.16.1.jar` |
| 1.16.2 | the dev build for 1.16.2 (tested: 0.0.0-dev.20200912.201012) | 0.10.0-dev.21 (tested: 0.10.0-dev.21+arne.2) | `...-0.11.0+1.16.2.jar` |
| 1.16.3 | the dev build for 1.16.3 (tested: 0.0.0-dev.20200920.161640) | 0.10.0-dev.21 (tested: 0.10.0-dev.21+arne.1) | `...-0.11.0+1.16.3.jar` |
| 1.16.4 | the dev build for 1.16.4 (tested: 0.0.0-dev.20210716.154721) | 0.10.0-dev.21 (tested: 0.10.0-dev.21+arne.8) | `...-0.11.0+1.16.4.jar` |
| 1.16.5 | the dev build for 1.16.5 (tested: 0.0.0-dev.20210917.192300) | 0.10.0-dev.21 (tested: 0.10.0-dev.21+arne.8) | `...-0.11.0+1.16.5.jar` |
| 1.17 | the dev build for 1.17 (tested: 0.0.0-dev.20210703.150412) | 0.10.0-dev.22 (tested: 0.10.0-dev.22+beta.1) | `...-0.11.0+1.17.jar` |
| 1.17.1 | 0.9.x (tested: 0.9.0) | 0.10.x (tested: 0.10.0-dev.26) | `...-0.11.0+1.17.1.jar` |
| 1.18 | 0.9.x (tested: 0.9.1) | 0.10.x (tested: 0.10.0-dev.26) | `...-0.11.0+1.18.jar` |
| 1.18.1 | 0.10.x (tested: 0.10.4) | 0.11.x (tested: 0.11.8) | `...-0.11.0+1.18.1.jar` |
| 1.18.2 | 0.11.x (tested: 0.11.7) | 0.12.x (tested: 0.12.1) | `...-0.11.0+1.18.2.jar` |
| 1.19 | 0.12.x (tested: 0.12.2) | 0.13.x (tested: 0.13.0) | `...-0.11.0+1.19.jar` |
| 1.19.1 | 0.12.x (tested: 0.12.3) | 0.13.x (tested: 0.13.0) | `...-0.11.0+1.19.1.jar` |
| 1.19.2 | 0.12.x (tested: 0.12.7) | 0.13.x (tested: 0.13.0) | `...-0.11.0+1.19.2.jar` |
| 1.19.3 | 0.13.x (tested: 0.13.2) | 0.14.x (tested: 0.14.0) | `...-0.11.0+1.19.3.jar` |
| 1.19.4 | 0.14.2 or newer, older than 0.15.0 (tested: 0.14.7) | 0.15.2 or newer, older than 0.16.0 (tested: 0.15.4) | `...-0.11.0+1.19.4.jar` |
| 1.20.1 | 0.15.x (tested: 0.15.4) | 0.16.x (tested: 0.16.3) | `...-0.11.0+1.20.1.jar` |
| 1.20.2 | 0.16.x (tested: 0.16.1) | 0.17.x (tested: 0.17.0) | `...-0.11.0+1.20.2.jar` |
| 1.20.3 | 0.17.x (tested: 0.17.4) | 0.18.x (tested: 0.18.3) | `...-0.11.0+1.20.3.jar` |
| 1.20.4 | 0.17.x (tested: 0.17.4) | 0.18.x (tested: 0.18.3) | `...-0.11.0+1.20.4.jar` |
| 1.20.5 | 0.18.x (tested: 0.18.3) | 0.19.x (tested: 0.19.2) | `...-0.11.0+1.20.5.jar` |
| 1.20.6 | 0.18.x (tested: 0.18.3) | 0.19.x (tested: 0.19.2) | `...-0.11.0+1.20.6.jar` |
| 1.21 | 0.19.x (tested: 0.19.61) | 0.21.x (tested: 0.21.10) | `...-0.11.0+1.21.jar` |
| 1.21.1 | 0.19.x (tested: 0.19.61) | 0.21.x (tested: 0.21.10) | `...-0.11.0+1.21.1.jar` |
| 1.21.2 | 0.20.x (tested: 0.20.9) | 0.22.x (tested: 0.22.8) | `...-0.11.0+1.21.2.jar` |
| 1.21.3 | 0.20.x (tested: 0.20.9) | 0.22.x (tested: 0.22.8) | `...-0.11.0+1.21.3.jar` |
| 1.21.4 | 0.21.x (tested: 0.21.7) | 0.23.x (tested: 0.23.5) | `...-0.11.0+1.21.4.jar` |
| 1.21.5 | 0.22.x (tested: 0.22.5) | 0.24.x (tested: 0.24.3) | `...-0.11.0+1.21.5.jar` |
| 1.21.6 | 0.23.x (tested: 0.23.7) | 0.25.x (tested: 0.25.7) | `...-0.11.0+1.21.6.jar` |
| 1.21.7 | 0.23.x (tested: 0.23.7) | 0.25.x (tested: 0.25.7) | `...-0.11.0+1.21.7.jar` |
| 1.21.8 | 0.23.x (tested: 0.23.7) | 0.25.x (tested: 0.25.7) | `...-0.11.0+1.21.8.jar` |
| 1.21.9 | 0.24.x (tested: 0.24.9) | 0.26.x (tested: 0.26.8) | `...-0.11.0+1.21.9.jar` |
| 1.21.10 | 0.24.x (tested: 0.24.9) | 0.26.x (tested: 0.26.8) | `...-0.11.0+1.21.10.jar` |
| 1.21.11 | 0.26.x (tested: 0.26.16) | 0.27.x (tested: 0.27.20) | `...-0.11.0+1.21.11.jar` |
| 26.1 | 0.27.x (tested: 0.27.14) | 0.28.x (tested: 0.28.12) | `...-0.11.0+26.1.jar` |
| 26.1.1 | 0.27.x (tested: 0.27.14) | 0.28.x (tested: 0.28.12) | `...-0.11.0+26.1.1.jar` |
| 26.1.2 | 0.27.x (tested: 0.27.14) | 0.28.x (tested: 0.28.12) | `...-0.11.0+26.1.2.jar` |
| 26.2 | 0.28.x (tested: 0.28.8) | 0.29.x (tested: 0.29.6) | `...-0.11.0+26.2.jar` |
| 26.3 | 0.29.x (tested: 0.29.1) | 0.30.x (tested: 0.30.2) | `...-0.11.0+26.3.jar` |

Syncmatica: any version. Fabric API: 0.76.0 or newer (1.19 and 1.19.1: 0.58.0 or newer; 1.18 and 1.18.1: 0.44.0 or newer).

Fabric API for 1.20.x: 1.20.1 0.92.2 or newer, 1.20.2 0.91.6, 1.20.3 0.91.1, 1.20.4 0.97.2, 1.20.5 0.97.8, 1.20.6 0.100.8 (each or newer). Minecraft 1.20.5 and 1.20.6 need Java 21. There is no jar for Minecraft 1.20 itself, because Litematica has no build for it (use 1.20.1).

Fabric API for 1.16 to 1.17.1, 1.21.x and 26.x: 1.16 0.13.1 or newer, 1.16.1 0.18.0, 1.16.2 to 1.16.5 **0.42.0** (on 1.16.2 to 1.16.4 too, install 0.42.0+1.16, the one for 1.16.5; the Fabric API made for those versions does not work), 1.17 0.36.0, 1.17.1 0.46.1, 1.21 0.102.0, 1.21.1 0.116.17, 1.21.2 0.106.1, 1.21.3 0.114.1, 1.21.4 0.119.4, 1.21.5 0.128.2, 1.21.6 0.128.2, 1.21.7 0.129.0, 1.21.8 0.136.1, 1.21.9 0.134.1, 1.21.10 0.138.4, 1.21.11 0.141.6, 26.1 / 26.1.1 / 26.1.2 0.155.3, 26.2 0.161.0, 26.3 0.165.0 (each or newer). Start Minecraft 1.16 to 1.16.5 with **Java 17** (the default Java 8 of the launcher does not work). 1.17 and 1.17.1 need Java 16 or newer, 1.21 to 1.21.11 Java 21, 26.1 to 26.3 **Java 25**. With Syncmatica for 1.21 and later (tested: 0.3.14 for 1.21 to 1.21.5, 0.3.15 for 1.21.6 to 1.21.8, 0.3.16 for 1.21.9 and 1.21.10, 0.3.20 for 1.21.11 and 26.1 to 26.3), also install the **Fabric Permissions API** (at least on the server). Syncmatica for 1.16 to 1.17 was tested with 0.3.8. malilib for 1.17 exists only as a beta.

- Put the same jar on the server **and** on every client.
- A schematic must be **shared with Syncmatica** to be tracked; open its material list and tracking starts by itself.
- Optional: Mod Menu (opens the settings).
- The settings screen is also in Litematica's main menu.

## How to use

1. Share the schematic with Syncmatica and open its material list in Litematica.
2. Start tracking with the button at the top right ("Start sharing" or "Schematic: ...").
3. Decide who takes what in the right-hand column of each row. "Tools" at the top has bulk assigning, stats, history and more.

## For server owners

`config/litematica_materialshare_server.json` is created on the first start.

| Key | Meaning |
|---|---|
| `maxProjects` | How many schematics can be shared at once (1-64). Default 64 |

Data is stored in the world. Everybody with the mod sees all schematics and can edit them (every action is in the history).

## Differences between versions

All versions are built from the same source, so the features are the same. What differs per Minecraft version are the prerequisite mods and Java (see the table under "Installation").

- Java: start 1.16 to 1.16.5 with **Java 17**; 1.17 and 1.17.1 need Java 16 or newer, 1.18 to 1.20.4 Java 17, 1.20.5 to 1.21.11 **Java 21**, 26.1 to 26.3 **Java 25**.
- On 1.16 and 1.16.1 there is no check of the mod version while joining (the Fabric API of those versions cannot talk during the login). Everybody must use the same jar.
- There is no jar for Minecraft 1.20 itself (use 1.20.1).
- From 1.21.2 on, the server no longer sends the recipes to the players: the material breakdown may stay empty on a multiplayer server (it works in single player and for the player who opened the world to LAN).
- Only the 1.19.4 jar has no version in its name (`...-0.11.0+1.19.4.jar`).
- When a feature turns out to work differently on some version, a "Note for some versions" is written inside that feature's explanation.

## Compatibility

Litematica / malilib screens are only extended with mixin `@Inject`s; nothing of other mods is overwritten. Tested together with Sodium, Sodium Extra and Reese's Sodium Options. Buttons do not overlap at any GUI scale.

## ライセンスとリンク / License and links

- ライセンス: All Rights Reserved(LICENSE を見てください)/ License: All Rights Reserved (see LICENSE)
- Modrinth: https://modrinth.com/mod/litematica-material_list_share
- バグ報告・要望 / Issues: https://github.com/zyorokia926/litematica-MaterialShare/issues
- Litematica の作者とは関係のない、非公式のアドオンです。/ An unofficial add-on, not affiliated with the authors of Litematica.

## ビルド / Build

ビルドには、`libs/` に Litematica 0.14.7、malilib 0.15.4、Syncmatica、Mod Menu の jar を置く必要があります(このリポジトリには含めていません。`build.gradle` を見てください)。
Building needs the jars of Litematica 0.14.7, malilib 0.15.4, Syncmatica and Mod Menu in `libs/` (they are not part of this repository; see `build.gradle`).

### 1.19.4 以外の ver / Other versions

1.19.4 以外の ver の jar も、同じソースから作っています(ビルド用のスクリプトは、このリポジトリには入れていません)。配布は Modrinth です。

The jars for versions other than 1.19.4 are built from the same source (the build scripts are not part of this repository). They are distributed on Modrinth.
