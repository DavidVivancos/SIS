//! Self Improving Software: the smallest complete implementation.
//! The method is described in the book "Self Improving Software" by David Vivancos.

pub mod cycle;
pub mod judge;
pub mod ledger;
pub mod rng;
pub mod sha256;
pub mod stub;

pub use cycle::{Budget, Loop, Maker};
pub use judge::{Intent, Invariant, Judge, Measure, Proof};
pub use ledger::{name, Ledger};
pub use rng::Rng;
