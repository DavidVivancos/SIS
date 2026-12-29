//! The intent, and the judge: the only part of the loop that has to be trusted.

/// Something that must hold in every body that ever runs.
pub struct Invariant<B> {
    pub name: &'static str,
    pub holds: fn(&B) -> bool,
}

/// Something that may get better: here, less is always better.
pub struct Measure<B> {
    pub name: &'static str,
    pub of: fn(&B, u64) -> f64,
    pub weight: f64,
}

pub struct Intent<B> {
    pub purpose: &'static str,
    pub invariants: Vec<Invariant<B>>,
    pub measures: Vec<Measure<B>>,
}

pub struct Proof {
    pub mark: char, // '+' accept, '-' reject, '!' an invariant broke
    pub gain: f64,
    pub cost: u64,
    pub why: String,
}

impl Proof {
    pub fn refused(why: &str) -> Self {
        Proof { mark: '!', gain: 0.0, cost: 0, why: why.into() }
    }
}

pub struct Judge<B> {
    pub intent: Intent<B>,
    pub trials: u64, // paired observations of each measure
    pub doubt: f64,  // standard errors that the gain must clear
    pub least: f64,  // the smallest gain worth having
}

impl<B> Judge<B> {
    pub fn new(intent: Intent<B>) -> Self {
        Judge { intent, trials: 1, doubt: 0.0, least: 0.0 }
    }

    /// Compares a child with its parent, never with a wish.
    pub fn challenge(&self, child: &B, parent: &B) -> Proof {
        let mut cost = 0;
        for rule in &self.intent.invariants {
            cost += 1;
            if !(rule.holds)(child) {
                return Proof {
                    mark: '!',
                    gain: 0.0,
                    cost,
                    why: format!("broke: {}", rule.name),
                };
            }
        }
        let mut gains = Vec::new();
        for case in 0..self.trials {
            cost += 1;
            gains.push(
                self.intent
                    .measures
                    .iter()
                    .map(|m| {
                        let (old, new) =
                            ((m.of)(parent, case), (m.of)(child, case));
                        m.weight
                            * if old != 0.0 {
                                (old - new) / old.abs()
                            } else {
                                old - new
                            }
                    })
                    .sum::<f64>(),
            );
        }
        let n = gains.len() as f64;
        let mean = gains.iter().sum::<f64>() / n;
        let spread = gains.iter().map(|g| (g - mean).powi(2)).sum::<f64>();
        let error =
            if n > 1.0 { (spread / (n - 1.0) / n).sqrt() } else { 0.0 };
        let sure = mean - self.doubt * error > self.least; // when in doubt, keep
        Proof {
            mark: if sure { '+' } else { '-' },
            gain: mean,
            cost,
            why: String::new(),
        }
    }
}
