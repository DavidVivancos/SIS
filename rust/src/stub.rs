//! What a one-megabyte device keeps of the method: two slots and two bytes.
//! No heap, no operating system, no dependencies. The loop itself lives elsewhere.

/// The whole memory of the stub.
#[derive(Clone, Copy, PartialEq, Eq, Debug, Hash)]
#[repr(C)]
pub struct Stub {
    pub good: u8,  // the slot that has proved itself: 0 or 1
    pub tries: u8, // chances that the newcomer in the other slot has left
}

impl Stub {
    /// A new body is in the idle slot, and its seal is correct.
    pub fn offer(&mut self, chances: u8) {
        self.tries = chances;
    }

    /// Called at every start: which slot shall run? The chance is
    /// spent before the newcomer runs, so a crash costs it one.
    pub fn start(&mut self) -> u8 {
        if self.tries > 0 {
            self.tries -= 1;
            1 - self.good
        } else {
            self.good
        }
    }

    /// Called by a body that has done its work and is well.
    pub fn keep(&mut self, running: u8) {
        self.good = running & 1;
        self.tries = 0;
    }
}
