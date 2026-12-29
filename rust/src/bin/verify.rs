//! Checks a ledger written by anybody, in any language, and sums it up.
//!
//!     cargo run --release --bin verify -- state/ledger

use sis::Ledger;
use std::{collections::BTreeMap, env};

fn main() -> Result<(), String> {
    let path = env::args().nth(1).ok_or("which ledger?")?;
    let ledger = Ledger::open(path.into())?;
    let (mut marks, mut cost) = (BTreeMap::new(), 0u64);
    for line in &ledger.lines {
        let field: Vec<&str> = line.split('\t').collect();
        *marks.entry(field[1].to_string()).or_insert(0u64) += 1;
        cost += field[5].parse::<u64>().unwrap_or(0);
    }
    println!(
        "{} entries, chain intact, {cost} units spent",
        ledger.lines.len()
    );
    for (mark, count) in marks {
        println!("   {mark} {count:3}");
    }
    Ok(())
}
