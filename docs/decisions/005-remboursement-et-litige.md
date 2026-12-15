# 005. Remboursements et litiges autour du versement

**Contexte.** Chez Stripe, rembourser un client n'annule pas le transfert fait à
l'artisan. Sans règle, la plateforme paierait deux fois.

**Décision.**

| Situation | Règle |
| --- | --- |
| Remboursement avant le transfert | le transfert est abandonné dans la même transaction, puis le client est remboursé |
| Remboursement pendant le transfert (`EN_COURS`) | refusé, à refaire un instant après |
| Remboursement après le transfert | refusé : l'administrateur annule d'abord le versement, puis rembourse |
| Litige avant la confirmation | le client ne peut plus confirmer ; l'administrateur libère ou rembourse |
| Litige après la libération, avant le transfert | le versement automatique est retenu ; l'administrateur relance ou rembourse |
| Litige après le transfert | rien d'automatique : l'administrateur décide d'annuler le versement |
| Remboursement ou annulation **partiels** faits dans Stripe | ignorés : Mainforte ne gère que des montants entiers |

**Conséquences.**
- Un litige reste affiché même gagné : tous les `charge.dispute.*` le signalent, et le
  site ne suit pas son issue. Elle se lit dans Stripe.
- Stripe n'annule un transfert que si le solde disponible de l'artisan le permet. Sinon,
  l'administrateur règle le cas à la main.
