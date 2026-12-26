/**
 * The first question of scenario 001, for visitors without an account. The API only shows scenarios to people who are
 * logged in, so the text is repeated here. A test checks that it still matches the content file.
 */
export const landingScenario = {
  title: 'Something went wrong',
  skill: 'Can return useful API errors',
  messages: [
    { from: 'Aling Nena', role: 'Customer', text: "My payment failed and it only says 'Something went wrong'. What do I do?" },
    { from: 'Sir Ramon', role: 'CEO', text: "It's payday. We can't look broken today." },
    { from: "Ma'am Reyes", role: 'Product Manager', text: 'Customers need to know why it failed and what to do next.' },
    { from: 'Kuya Migs', role: 'Senior Developer', text: 'Check the logs before you touch anything.' },
  ],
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
  ],
}
