const passLineFlow = [
  { roll: '7 or 11', result: 'win', note: 'A "natural" — pays even money, then a new come-out begins.' },
  { roll: '2, 3, or 12', result: 'lose', note: '"Craps" — the bet loses, then a new come-out begins.' },
  { roll: '4, 5, 6, 8, 9, 10', result: 'point', note: 'That number becomes the point. Now you want it to repeat before a 7.' },
]

const placePayouts = [
  { number: '4 or 10', pays: '9 : 5', edge: '6.67%' },
  { number: '5 or 9', pays: '7 : 5', edge: '4.00%' },
  { number: '6 or 8', pays: '7 : 6', edge: '1.52%' },
]

export default function HelpPage() {
  return (
    <div>
      <div className="panel help">
        <h2>How to play craps</h2>
        <p>
          Craps is a dice game where a pair of dice is rolled and players bet on the outcome. There
          are only 36 combinations of two dice — the whole game comes down to how often each total
          shows up. This app's table currently supports the two most common bets: the{' '}
          <strong>Pass Line</strong> and <strong>Place</strong> bets.
        </p>
      </div>

      <div className="panel help">
        <h2>The come-out roll & the point</h2>
        <p>
          Every round starts with a <strong>come-out roll</strong>. What happens next depends on that
          first roll of the round:
        </p>
        <ul className="help-list">
          {passLineFlow.map((row) => (
            <li key={row.roll}>
              <span className={`pill pill-${row.result}`}>{row.roll}</span>
              <span>{row.note}</span>
            </li>
          ))}
        </ul>
        <p>
          Once a point is set, the shooter keeps rolling. Hitting the point again wins; rolling a{' '}
          <strong>7</strong> first is a <strong>seven-out</strong> — the round ends and a new come-out
          begins. That's why you can only make a Pass Line bet on the come-out, and place bets once a
          point is on.
        </p>
      </div>

      <div className="panel help">
        <h2>Pass Line</h2>
        <p>
          The most fundamental bet. You put it down on the come-out and it rides through the whole
          round. It pays <strong>even money</strong> (bet $10, win $10) and has one of the lowest
          house edges on the table — about <strong>1.41%</strong>, meaning the casino keeps roughly
          $1.41 of every $100 wagered over the long run.
        </p>
      </div>

      <div className="panel help">
        <h2>Place bets</h2>
        <p>
          Once a point is established you can bet that a specific number (4, 5, 6, 8, 9, or 10) will
          roll before the next 7. Different numbers pay differently because they show up at different
          rates — the 6 and 8 are the best deals:
        </p>
        <table className="help-table">
          <thead>
            <tr>
              <th>Number</th>
              <th>Pays</th>
              <th>House edge</th>
            </tr>
          </thead>
          <tbody>
            {placePayouts.map((row) => (
              <tr key={row.number}>
                <td>{row.number}</td>
                <td>{row.pays}</td>
                <td>{row.edge}</td>
              </tr>
            ))}
          </tbody>
        </table>
        <p className="help-tip">
          Tip: to get the full payout, bet place-6 and place-8 in multiples of $6, and place-4/5/9/10
          in multiples of $5 — otherwise the payout rounds down in the house's favor.
        </p>
      </div>

      <div className="panel help">
        <h2>A word on odds & the house edge</h2>
        <p>
          "House edge" is just the average percentage of each bet the casino expects to keep. Lower is
          better for you. The <strong>Free Odds</strong> bet — placed behind a Pass Line bet once a
          point is on — is the only bet in the casino with a <strong>0% house edge</strong>: it pays
          true odds (2:1 on 4/10, 3:2 on 5/9, 6:5 on 6/8). The console version of this game already
          supports odds, don't-pass, come/don't-come, and field bets; they haven't reached this web
          table yet.
        </p>
      </div>

      <div className="panel help">
        <h2>Try it out</h2>
        <p>
          Head to <strong>Play</strong> to sit at the table with a bankroll, or the{' '}
          <strong>Strategy Simulator</strong> to run a betting pattern across thousands of shooters and
          see how it holds up over the long run.
        </p>
      </div>
    </div>
  )
}
