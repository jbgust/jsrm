# Règles pour Claude

## Git

- **Ne jamais pousser** (`git push`, ni aucune autre forme de publication sur un dépôt distant).
- Ne commiter que sur demande explicite, sur la branche demandée (ou la branche courante si aucune n'est donnée).
- **Préfixer le titre de chaque commit par `Claude: `**, par exemple `Claude: Add rocket design`.
- Ne mettre dans un commit que les fichiers modifiés par Claude. Le travail en cours de l'utilisateur
  (par exemple `.gitignore`, `docker-compose.yml`, `.env.example`, `.vscode/`) reste hors des commits.
- **Tous les commits portent l'identité de l'utilisateur** (auteur et committer), celle de ses commits
  dans l'historique du dépôt, jamais une identité « Claude ». Ne pas modifier la configuration git :
  passer l'identité avec `git -c user.name=... -c user.email=...`.
- Terminer le message de commit par la ligne `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
