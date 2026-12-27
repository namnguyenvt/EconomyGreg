| Command | Function |
|---|---|
| `/economygreg balance` | Check wallet and bank balances |
| `/economygreg history` | View recent transactions |
| `/economygreg bank` | Open ATM |
| `/economygreg market` | Open trading interface |
| `/economygreg pay Steve 12.55` | Pay Ŧ12.55 |
| `/economygreg withdraw 100 2` | Withdraw two Ŧ100 notes |
| `/economygreg deposit 50c 4` | Deposit four 50¢ coins |
| `/economygreg bank save 20` | Deposit Ŧ20 into savings |
| `/economygreg bank draw 10` | Withdraw Ŧ10 from savings |
| `/economygreg bank borrow 10` | Borrow Ŧ10 |
| `/economygreg bank repay` | Repay the outstanding loan |
| `/economygreg redeem` | Redeem legacy currency in Upgrade edition |

| Denomination | Inventory name | Emblem |
|---|---|---|
| Ŧ100 | One Hundred Terrons | Blast furnace |
| Ŧ50 | Fifty Terrons | Steam turbine |
| Ŧ20 | Twenty Terrons | Locomotive |
| Ŧ10 | Ten Terrons | Waterwheel |
| Ŧ5 | Five Terrons | Anvil |
| Ŧ2 | Two Terrons | Steel gear |
| Ŧ1 | One Terron | Bronze gear |
| 50¢ | Fifty Terron Cents | Hammer |
| 20¢ | Twenty Terron Cents | Pickaxe |
| 10¢ | Ten Terron Cents | Wheat sheaf |
| 5¢ | Five Terron Cents | Flint |

These are the reference prices at 64 units, as specified in your document.
Dynamic pricing
The purchase formula is:

\[
P_{\text{buy}}=
\left\lceil
\frac{B(192-S)}{128\times0.05}
\right\rceil\times0.05
\]

Where:
- \(B\) is the reference buy price in Terrons.
- \(S\) is the current stock.
- Prices round upwards to 5¢ increments.
  The selling formula is:
  \[
  P_{\text{sell}}=
  \left\lfloor
  \frac{0.70P_{\text{buy}}(S+1)}{0.05}
  \right\rfloor\times0.05
  \]