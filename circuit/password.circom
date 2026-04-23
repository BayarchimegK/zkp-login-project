pragma circom 2.0.0;

template PasswordCheck() {
    signal input password;
    signal input hash;   // ? make it INPUT (public)

    hash === password * password; // constraint
}

component main {public [hash]} = PasswordCheck();