//! The ledger: one line per attempt, append only, chained by hash.
//! The format is the one of python/sis/ledger.py: both versions share it.

use crate::judge::Proof;
use crate::sha256::digest;
use std::fs::{self, OpenOptions};
use std::io::{ErrorKind, Write};
use std::path::PathBuf;

/// Bodies are known by their content, never by a version number.
pub fn name(body: &str) -> String {
    digest(body.as_bytes())[..12].to_string()
}

#[derive(Default)]
pub struct Ledger {
    path: Option<PathBuf>,
    pub lines: Vec<String>,
}

impl Ledger {
    /// Open a ledger, or start one. A broken chain is an error, not a warning.
    pub fn open(path: PathBuf) -> Result<Self, String> {
        let text = match fs::read_to_string(&path) {
            Ok(text) => text,
            Err(e) if e.kind() == ErrorKind::NotFound => String::new(),
            Err(e) => return Err(format!("the ledger cannot be read: {e}")),
        };
        let lines = text.lines().map(String::from).collect();
        let ledger = Ledger { path: Some(path), lines };
        ledger.verify()?;
        Ok(ledger)
    }

    pub fn last_link(&self) -> &str {
        match self.lines.last() {
            Some(line) => line.rsplit('\t').next().unwrap(),
            None => "0000000000000000",
        }
    }

    /// The past seeds the future: any loop can be replayed from here.
    pub fn seed(&self) -> u64 {
        u64::from_str_radix(self.last_link(), 16).unwrap()
    }

    /// Write one attempt down: what happened to which child of which parent.
    pub fn remember(
        &mut self,
        proof: &Proof,
        names: &(String, String),
        cost: u64,
        why: &str,
    ) {
        let n = self.lines.len();
        let (parent, child) = names;
        let (mark, gain) = (proof.mark, proof.gain);
        let why = why.split_whitespace().collect::<Vec<_>>().join(" ");
        let text = format!(
            "{n}\t{mark}\t{parent}\t{child}\t{gain:+.6}\t{cost}\t{why}"
        );
        let link =
            &digest(format!("{}\n{text}", self.last_link()).as_bytes())[..16];
        let line = format!("{text}\t{link}");
        if let Some(path) = &self.path {
            let mut file = OpenOptions::new()
                .create(true)
                .append(true)
                .open(path)
                .unwrap();
            writeln!(file, "{line}").unwrap();
        }
        self.lines.push(line);
    }

    /// The name of the body that should be alive now.
    pub fn current(&self) -> Option<&str> {
        self.lines.iter().rev().find_map(|line| {
            let part: Vec<&str> = line.split('\t').collect();
            matches!(part[1], "=" | "+" | "<").then(|| part[3])
        })
    }

    /// Where did this body come from, and what did it promise?
    pub fn parent_of(&self, child: &str) -> Option<(String, f64)> {
        self.lines.iter().rev().find_map(|line| {
            let part: Vec<&str> = line.split('\t').collect();
            (part[1] == "+" && part[3] == child).then(|| {
                (part[2].to_string(), part[4].parse().unwrap_or(0.0))
            })
        })
    }

    /// Recompute every link. One altered byte breaks the chain.
    pub fn verify(&self) -> Result<(), String> {
        let mut link = "0000000000000000".to_string();
        for (n, line) in self.lines.iter().enumerate() {
            let broken = || format!("ledger broken at entry {n}");
            let (text, found) = line.rsplit_once('\t').ok_or_else(broken)?;
            link = digest(format!("{link}\n{text}").as_bytes())[..16]
                .to_string();
            if link != found {
                return Err(broken());
            }
        }
        Ok(())
    }
}
