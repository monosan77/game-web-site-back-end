## 回答言語

ユーザーへの回答は、作業途中の報告・最終まとめを含めてすべて日本語で書くこと（コード・コマンド・識別子はそのままでよい）。

# プロジェクト共通ドキュメント

要件定義・API設計・認証設計・データモデルなど、front-endと共有する設計ドキュメントは `../doc-repo/` にある。作業前に `../doc-repo/AGENTS.md` を読むこと。

クラウド（Claude アプリの Code タブ・claude.ai/code）のセッションでは、doc-repo はリポジトリ名のフォルダ（`../game-web-site-doc-repo/` など、作業ディレクトリの親を `ls` して確かめる）にある。`../doc-repo/` と書いてあるところは読み替える。

ブランチ・PR の進め方と、クラウドで作業するときの違い（lefthook を止めていること、画面の確認は本番の下書きで行うことなど）は `../doc-repo/05-workflow/workflow.md` にある。作業を始める前に読むこと。

back-end実装固有のドキュメント（ディレクトリ構成など）は [docs/backend-directory-structure.md](./docs/backend-directory-structure.md) を参照する。
テストの実行方法・書き方は [docs/backend-testing.md](./docs/backend-testing.md) を参照する。
