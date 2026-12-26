/**
 * The start and the end of scenario 001, for visitors without an account. The API only shows scenarios to people who are
 * logged in, so the text is repeated here. A test checks that it still matches the content file.
 */
export const landingScenario = {
  title: 'Something went wrong',
  skill: 'Can return useful API errors',
  messages: [
    { from: 'Aling Nena', role: 'Customer', text: "My payment failed and it only says 'Something went wrong'. What do I do?" },
    { from: 'Sir Ramon', role: 'CEO', text: "It's payday. We can't look broken today." },
    { from: "Ma'am Reyes", role: 'Product Manager', text: 'Customers need to know why it failed and what to do next.' },
    {
      from: 'Ate Liza',
      role: 'Customer Support',
      text: "I have 37 of these today. I can't tell them anything either, because I see the same message.",
    },
    { from: 'Kuya Migs', role: 'Senior Developer', text: 'Check the logs before you touch anything.' },
  ],
  /** The line of the log that matters, without its time. */
  log: 'POST /payments 500 InsufficientBalanceException',
  question: 'What is the actual problem?',
  choices: [
    { id: 'a', text: 'The server is down', correct: false, feedback: 'The server received the request and replied.' },
    {
      id: 'b',
      text: 'An expected case is returned as a server error',
      correct: true,
      feedback: "Right. A low balance isn't a server crash.",
    },
    {
      id: 'c',
      text: 'The payment worked, but the app shows an error message anyway',
      correct: false,
      feedback: 'The log says InsufficientBalanceException, so the payment was refused.',
    },
  ],
  spot: {
    question: 'Which line hides the real reason?',
    lines: [
      'try {',
      '  return ResponseEntity.ok(service.pay(request));',
      '} catch (Exception e) {',
      '  return ResponseEntity.status(500).body("Something went wrong");',
      '}',
    ],
    correctLine: 4,
    feedback: {
      correct: 'Yes. Every failure becomes the same 500 and the same message.',
      incorrect: 'Look for where the response to the customer is decided.',
    },
  },
  /** From the ticket, and the time from the log. */
  payment: { amount: '500 pesos', balance: '320 pesos', time: '9:14' },
  /** What the customer reads once the scenario is finished. */
  clearMessage: 'Your balance is too low. Cash in and try again.',
}

/** Every scenario, in the order they are played. */
export const scenarioGroups = [
  {
    difficulty: 'Beginner',
    scenarios: [
      { title: 'Something went wrong', skill: 'Can return useful API errors' },
      { title: 'The vanishing payees', skill: 'Can design URLs that are safe to open' },
    ],
  },
  {
    difficulty: 'Intermediate',
    scenarios: [
      { title: 'Logged out again', skill: 'Can keep an API working across several servers' },
      { title: 'Charged twice', skill: 'Can make payments safe to retry' },
      { title: "Someone else's balance", skill: 'Can keep personal answers out of shared caches' },
    ],
  },
  {
    difficulty: 'Advanced',
    scenarios: [
      { title: 'The missing QR codes', skill: "Can tell 'not found' from 'could not check'" },
      { title: 'One balance, spent twice', skill: 'Can protect a balance from simultaneous requests' },
    ],
  },
]
