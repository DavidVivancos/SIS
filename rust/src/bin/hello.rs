//! The first program of the book. It continues any ledger begun by the
//! Python version, and the Python version continues this one.
//!
//!     cargo run --release --bin hello -- state 400

use sis::{
    Budget, Intent, Invariant, Judge, Ledger, Loop, Maker, Measure, Rng,
};
use std::{env, fs, path::Path};

const WANT: &str = "hello, world";
const ABC: &str = " ,abcdefghijklmnopqrstuvwxyz";

fn misses(text: &String, _case: u64) -> f64 {
    text.bytes().zip(WANT.bytes()).filter(|(a, b)| a != b).count() as f64
}

/// Blind: it knows the alphabet and nothing else.
struct OneLetter {
    at: usize,
    letter: char,
}

impl Maker<String> for OneLetter {
    type Idea = String;

    fn suppose(&mut self, body: &String, rng: &mut Rng) -> String {
        self.at = rng.below(body.len());
        self.letter = ABC.as_bytes()[rng.below(ABC.len())] as char;
        format!(
            "{}:{}",
            self.at,
            if self.letter == ' ' { '_' } else { self.letter }
        )
    }

    fn build(&mut self, body: &String, _idea: &String) -> String {
        format!("{}{}{}", &body[..self.at], self.letter, &body[self.at + 1..])
    }
}

fn main() -> Result<(), String> {
    let mut args = env::args().skip(1);
    let folder = args.next().unwrap_or("state".into());
    let cycles: u64 = args.next().and_then(|n| n.parse().ok()).unwrap_or(400);
    fs::create_dir_all(&folder).map_err(|e| e.to_string())?;
    let place = Path::new(&folder).join("body");
    let mut work = Loop {
        judge: Judge::new(Intent {
            purpose: "say hello",
            invariants: vec![
                Invariant {
                    name: "twelve letters",
                    holds: |t: &String| t.len() == 12,
                },
                Invariant {
                    name: "only the alphabet",
                    holds: |t: &String| t.chars().all(|c| ABC.contains(c)),
                },
            ],
            measures: vec![Measure {
                name: "misses",
                of: misses,
                weight: 1.0,
            }],
        }),
        budget: Budget { units: cycles * 4, reserve: 0 },
        boundary: |_, new| new.len() <= 64,
        maker: OneLetter { at: 0, letter: ' ' },
        body: fs::read_to_string(&place).unwrap_or("zqjx mwvkp f".into()),
        ledger: Ledger::open(Path::new(&folder).join("ledger"))?,
        text: |b| b.clone(),
        shelf: Vec::new(),
    };
    work.run()?;
    fs::write(&place, &work.body).map_err(|e| e.to_string())?;
    println!(
        "{} attempts, {} misses: {}",
        work.ledger.lines.len() - 1,
        misses(&work.body, 0),
        work.body
    );
    Ok(())
}
