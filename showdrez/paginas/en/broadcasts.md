---
chave: broadcasts
titulo: About broadcasts
---
A broadcast shows, live, the games of a tournament played somewhere else: in a playing hall, on electronic boards or with someone entering the moves.

## How to watch

- Open **Watch > [Broadcasts](/broadcast)** and pick a tournament. No account needed.
- **Boards** shows every game of the round. Tap one to follow it move by move, with computer analysis.
- Moves arrive on their own, no need to reload. Some organizers ask for a delay of a few minutes.
- With an account, turn on **Subscribe** to know when the next round starts.

The broadcasts page lists the **official** ones, chosen by the Showdrez team. **Community** broadcasts open from the link shared by the organizer.

## Want to broadcast your tournament?

Only authorized accounts can create broadcasts. To ask for authorization, write to **showdrez@gmail.com** with:

1. your Showdrez Play username;
2. the name, city and dates of the tournament;
3. where the moves will come from (see the sources below).

Once authorized, open **Broadcasts > My broadcasts > New live broadcast**. First you register the tournament, then each round.

## Where moves can come from

### LiveChess Cloud (DGT boards)

Choose **Single PGN or LiveChess Cloud (DGT) URL** and paste the broadcast address ending with the round number: `https://view.livechesscloud.com/#tournament-id/1`.

### PGN link

Any public PGN file that is updated during the round. Showdrez checks the link every few seconds. It must open without a password and without redirecting.

### Showdrez Live

[Showdrez Live](https://live.showdrez.com) is our electronic scoresheet app. In Live's arbiter panel, open the tournament, go to the broadcast section, find the PGN link of each round and copy it. Here, choose **Single PGN or LiveChess Cloud (DGT) URL** and paste it. It looks like this: `https://live.showdrez.com/api/live/v1/tournament-name/rodada/1.pgn`.

Leave **Delay in seconds** empty: the delay set in Live is already applied, and the two would add up.

### API push

For programs that send the moves straight to us. Choose **API push or PGN upload** and save the round: the page shows the push address. The program needs an [access token](/account/oauth/token) with the `study:write` permission. On every move it sends the PGN of the games with all the moves so far:

```
POST https://showdrez.com/api/broadcast/round/ROUND-ID/push
Authorization: Bearer YOUR-TOKEN
Content-Type: text/plain
```

The token works like a password: never share it.

### PGN upload

Choose **API push or PGN upload**, save, open the round page, go to the **1 Game** tab (below the chat) and use **Add a new chapter**, **PGN** tab. Good for publishing games after the round.

## Tips

- Test first, with a **private** broadcast and an old PGN.
- Each round shows up to 100 games.
- Make sure the tournament organizers allow the broadcast.

Questions? See the [Contact](/contact) page.
