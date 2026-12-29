use sis::sha256::digest;
use sis::{Budget, Intent, Judge, Ledger, Loop, Maker, Measure, Proof, Rng};

#[test]
fn known_numbers() {
    assert_eq!(Rng::new(0).next(), 0xE220_A839_7B1D_CDAF);
    assert_eq!(
        digest(b"abc"),
        "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
    );
    assert_eq!(digest(&[b'a'; 200]).len(), 64);
}

#[test]
fn one_altered_byte_breaks_the_chain() {
    let mut ledger = Ledger::default();
    for n in 0..5 {
        let names = ("a".to_string(), "b".to_string());
        ledger.remember(&Proof::refused(""), &names, 1, &format!("try {n}"));
    }
    assert!(ledger.verify().is_ok());
    ledger.lines[2] = ledger.lines[2].replace("try 2", "try 3");
    assert_eq!(ledger.verify(), Err("ledger broken at entry 2".into()));
}

/// A damaged file is not an empty one.
#[test]
fn what_cannot_be_read_is_not_a_new_ledger() {
    let place = std::env::temp_dir().join("sis-damaged-ledger");
    std::fs::write(&place, b"0\t=\t\xC3(\n").unwrap();
    assert!(Ledger::open(place).is_err());
}

struct OneLess;

impl Maker<i64> for OneLess {
    type Idea = &'static str;
    fn suppose(&mut self, _body: &i64, _rng: &mut Rng) -> Self::Idea {
        "one less"
    }
    fn build(&mut self, body: &i64, _idea: &Self::Idea) -> i64 {
        body - 1
    }
}

#[test]
fn nothing_that_enters_is_beyond_recall() {
    let mut work = Loop {
        judge: Judge::new(Intent {
            purpose: "be small",
            invariants: vec![],
            measures: vec![Measure {
                name: "size",
                of: |b: &i64, _| *b as f64,
                weight: 1.0,
            }],
        }),
        budget: Budget { units: 7, reserve: 3 },
        boundary: |_, _| true,
        maker: OneLess,
        body: 10,
        ledger: Ledger::default(),
        text: |b| b.to_string(),
        shelf: Vec::new(),
    };
    work.run().unwrap();
    assert_eq!((work.body, work.budget.units), (8, 3)); // the reserve stays
    assert!(work.back("the world complained"));
    assert_eq!(work.body, 9);
    assert!(work.back("and complained again"));
    assert_eq!(work.body, 10);
    assert!(!work.back("born this way"));
    let marks: String = work
        .ledger
        .lines
        .iter()
        .map(|l| l.split('\t').nth(1).unwrap())
        .collect();
    assert_eq!(marks, "=++<<");
    assert!(work.ledger.verify().is_ok());
}

/// The 800 attempts of the book, compared byte by byte with the ledger that
/// the Python version wrote.
#[test]
fn the_golden_life_repeats_itself() {
    let folder = std::env::temp_dir().join("sis-golden-life");
    let _ = std::fs::remove_dir_all(&folder);
    for attempts in ["300", "500"] {
        let done = std::process::Command::new(env!("CARGO_BIN_EXE_hello"))
            .args([folder.to_str().unwrap(), attempts])
            .status()
            .unwrap();
        assert!(done.success());
    }
    let mine = std::fs::read(folder.join("ledger")).unwrap();
    let golden = std::fs::read("../golden/hello.ledger").unwrap();
    assert!(mine == golden, "this life is not the one in the book");
    // a body that somebody touched is refused
    std::fs::write(folder.join("body"), "hello, wokld").unwrap();
    let done = std::process::Command::new(env!("CARGO_BIN_EXE_hello"))
        .args([folder.to_str().unwrap(), "1"])
        .status()
        .unwrap();
    assert!(!done.success());
}
