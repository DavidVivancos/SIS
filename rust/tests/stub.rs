//! The stub is so small that we do not test it: we try everything.

use sis::stub::Stub;
use std::collections::HashSet;

/// Follow every possible history of a device whose newcomers may be sound or
/// broken, with the power failing at any moment, and check three promises.
#[test]
fn every_history_is_safe() {
    let mut seen = HashSet::new();
    // state: the stub, which slot holds a sound body, the slot now running
    let mut todo = vec![(Stub { good: 0, tries: 0 }, [true, false], 0u8)];
    while let Some(state) = todo.pop() {
        if !seen.insert(state) {
            continue;
        }
        let (stub, sound, running) = state;
        // promise 1: the slot marked good always holds a sound body
        assert!(sound[stub.good as usize]);
        // promise 2: if nobody says that all is well, the fourth start at the
        // latest runs a sound body again
        let mut later = stub;
        let fourth = (0..4).map(|_| later.start()).last().unwrap();
        assert!(sound[fourth as usize]);
        // the power fails, or the device restarts
        let mut next = stub;
        let slot = next.start();
        todo.push((next, sound, slot));
        // a sound body that is running may say that all is well
        if sound[running as usize] {
            let mut next = stub;
            next.keep(running);
            todo.push((next, sound, running));
        }
        // somebody writes a newcomer, sound or broken, in the idle slot,
        // but only while the good body is the one that runs
        if running == stub.good && stub.tries == 0 {
            for quality in [true, false] {
                let mut next = stub;
                let mut shelf = sound;
                shelf[1 - stub.good as usize] = quality;
                next.offer(3);
                todo.push((next, shelf, running));
            }
        }
    }
    // promise 3: that was everything
    assert!(seen.len() < 100, "{} states", seen.len());
    println!("{} states visited, all safe", seen.len());
}
