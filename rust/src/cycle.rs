//! The loop: seven movements, always in this order.

use crate::judge::{Judge, Proof};
use crate::ledger::{name, Ledger};
use crate::rng::Rng;
use std::fmt::Display;

/// Anything that proposes. The loop never needs to trust it.
pub trait Maker<B> {
    type Idea: Display;
    fn suppose(&mut self, body: &B, rng: &mut Rng) -> Self::Idea;
    fn build(&mut self, body: &B, idea: &Self::Idea) -> B;
    fn cost(&self) -> u64 {
        1
    }
}

pub struct Budget {
    pub units: u64,
    pub reserve: u64, // never spent: it pays for the way back
}

impl Budget {
    pub fn allows(&self, cost: u64) -> bool {
        self.units >= self.reserve + cost
    }

    pub fn spend(&mut self, cost: u64) {
        self.units = self.units.saturating_sub(cost);
    }
}

pub struct Loop<B, M> {
    pub judge: Judge<B>, // given, with the intent inside
    pub budget: Budget,  // given
    pub boundary: fn(&B, &B) -> bool, // given
    pub maker: M,        // hired
    pub body: B,         // grown
    pub ledger: Ledger,  // grown
    pub text: fn(&B) -> String, // how a body is written down
    pub shelf: Vec<(String, B)>, // every body that entered, by name
}

impl<B: Clone, M: Maker<B>> Loop<B, M> {
    /// The first entry of an empty ledger records why the software exists.
    /// A ledger that exists already has to know this body.
    pub fn begin(&mut self) -> Result<(), String> {
        let name = self.name(&self.body);
        self.shelf.push((name.clone(), self.body.clone()));
        if let Some(known) = self.ledger.current() {
            if known != name {
                return Err(
                    "this is not the body that the ledger knows".into()
                );
            }
        } else {
            let names = ("-".repeat(12), name);
            let birth =
                Proof { mark: '=', gain: 0.0, cost: 0, why: String::new() };
            self.ledger.remember(
                &birth,
                &names,
                0,
                self.judge.intent.purpose,
            );
        }
        Ok(())
    }

    /// One turn. Returns false when it is time to rest.
    pub fn cycle(&mut self) -> bool {
        if !self.budget.allows(1) {
            return false; // stasis
        }
        let mut rng = Rng::new(self.ledger.seed());
        // 1 sense, 2 diagnose: here there is only one place to look
        let idea = self.maker.suppose(&self.body, &mut rng); // 3
        let child = self.maker.build(&self.body, &idea); // 4
        let proof = if (self.boundary)(&self.body, &child) {
            self.judge.challenge(&child, &self.body) // 5
        } else {
            Proof::refused("left the boundary")
        };
        let names = (self.name(&self.body), self.name(&child));
        let cost = self.maker.cost() + proof.cost;
        if proof.mark == '+' {
            self.shelf.push((names.1.clone(), child.clone()));
            self.body = child; // 6 decide
        }
        self.budget.spend(cost);
        let why = format!("{idea} {}", proof.why);
        self.ledger.remember(&proof, &names, cost, &why); // 7
        true
    }

    fn name(&self, body: &B) -> String {
        name(&(self.text)(body))
    }

    pub fn run(&mut self) -> Result<(), String> {
        self.begin()?;
        while self.cycle() {}
        Ok(())
    }

    /// The way back: return to the parent of the current body.
    pub fn back(&mut self, why: &str) -> bool {
        let here = self.name(&self.body);
        let Some((parent, gain)) = self.ledger.parent_of(&here) else {
            return false; // born this way
        };
        let Some(kept) = self.shelf.iter().find(|b| b.0 == parent) else {
            return false; // it was not kept
        };
        self.body = kept.1.clone();
        self.budget.spend(1); // from the reserve
        let step =
            Proof { mark: '<', gain: -gain, cost: 1, why: String::new() };
        self.ledger.remember(&step, &(here, parent), 1, why);
        true
    }
}
