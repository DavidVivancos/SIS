//! A sine for a machine that has none, grown by the same loop as in Python.

use sis::{
    Budget, Intent, Invariant, Judge, Ledger, Loop, Maker, Measure, Rng,
};
use std::f64::consts::PI;

type Body = [f64; 3];
const TAYLOR: Body = [1.0, -1.0 / 6.0, 1.0 / 120.0];

fn worst_error(c: &Body, _case: u64) -> f64 {
    (0..257)
        .map(|i| {
            let x = i as f64 * PI / 512.0;
            let x2 = x * x;
            (x * (c[0] + x2 * (c[1] + x2 * c[2])) - x.sin()).abs()
        })
        .fold(0.0, f64::max)
}

struct Nudge(Body);

impl Maker<Body> for Nudge {
    type Idea = String;

    fn suppose(&mut self, _body: &Body, rng: &mut Rng) -> String {
        let size = 10f64.powf(-6.0 + 5.0 * rng.unit());
        let one = rng.below(3);
        let all = rng.unit() < 0.5;
        for i in 0..3 {
            self.0[i] =
                if all || i == one { size * rng.normal() } else { 0.0 };
        }
        format!(
            "nudge {:+.1e} {:+.1e} {:+.1e}",
            self.0[0], self.0[1], self.0[2]
        )
    }

    fn build(&mut self, body: &Body, _idea: &String) -> Body {
        [body[0] + self.0[0], body[1] + self.0[1], body[2] + self.0[2]]
    }
}

fn main() -> Result<(), String> {
    let mut work = Loop {
        judge: Judge::new(Intent {
            purpose: "sine from 0 to 90 degrees in four multiplications",
            invariants: vec![Invariant {
                name: "no wild numbers",
                holds: |c: &Body| c.iter().all(|v| v.abs() < 2.0),
            }],
            measures: vec![Measure {
                name: "worst error",
                of: worst_error,
                weight: 1.0,
            }],
        }),
        budget: Budget { units: 20_000 * 3, reserve: 0 },
        boundary: |_, _| true,
        maker: Nudge([0.0; 3]),
        body: TAYLOR,
        ledger: Ledger::default(),
        text: |b| format!("{b:?}"),
        shelf: Vec::new(),
    };
    work.run()?;
    println!("textbook   {:.6}   {TAYLOR:?}", worst_error(&TAYLOR, 0));
    println!(
        "the loop   {:.6}   {:?}",
        worst_error(&work.body, 0),
        work.body
    );
    println!("{} attempts", work.ledger.lines.len() - 1);
    Ok(())
}
