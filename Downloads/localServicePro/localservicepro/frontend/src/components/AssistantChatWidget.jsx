import { useMemo, useState } from 'react';
import axiosClient from '../api/axiosClient';
import { useAuth } from '../context/AuthContext';

const ROLE_PROMPTS = {
  USER: [
    'What should I book for AC not cooling? Budget 1500, urgent',
    'Find cheapest plumbing providers this week',
    'Help me book for tomorrow evening',
  ],
  PROVIDER: [
    'Improve my service title for better bookings',
    'Rewrite my service description',
    'Make my listing clearer for emergency requests',
  ],
  ADMIN: [
    'Summarize weekly revenue',
    'Show booking anomalies this week',
    'Weekly booking status summary',
  ],
};

function messageFromError(err) {
  const data = err?.response?.data;
  if (typeof data === 'string' && data.trim()) return data;
  if (data?.message) return data.message;
  return 'Assistant is unavailable right now. Please try again.';
}

function normalizeMessage(text) {
  return (text || '').trim().toLowerCase();
}

function summarizeIntent(intent) {
  if (!intent) return 'General help';
  const normalized = intent.toUpperCase();
  if (normalized.includes('BOOK')) return 'Booking guidance';
  if (normalized.includes('FIND_SERVICE') || normalized.includes('SERVICE')) return 'Service discovery';
  if (normalized.includes('PROVIDER') || normalized.includes('COPY')) return 'Provider listing improvement';
  if (normalized.includes('ADMIN') || normalized.includes('SUMMARY') || normalized.includes('ANOMAL')) return 'Admin analytics';
  if (normalized.includes('PRICE') || normalized.includes('BUDGET')) return 'Budget and pricing';
  return 'General help';
}

function detectIntentFromMessage(message, role) {
  const normalized = normalizeMessage(message);
  const bookingTerms = ['book', 'slot', 'time', 'reschedule', 'cancel'];
  const pricingTerms = ['budget', 'cheap', 'cheapest', 'price', 'cost'];
  const providerTerms = ['title', 'description', 'rewrite', 'improve', 'listing'];
  const adminTerms = ['revenue', 'anomaly', 'status', 'analytics', 'monitoring'];

  if (bookingTerms.some((term) => normalized.includes(term))) return 'BOOK_GUIDANCE_LOCAL';
  if (pricingTerms.some((term) => normalized.includes(term))) return 'FIND_SERVICE_LOCAL';
  if (role === 'PROVIDER' && providerTerms.some((term) => normalized.includes(term))) return 'PROVIDER_COPY_HELPER_LOCAL';
  if (role === 'ADMIN' && adminTerms.some((term) => normalized.includes(term))) return 'ADMIN_SUMMARY_LOCAL';
  return 'FAQ_LOCAL';
}

function buildDynamicPrompts(role, lastIntent, recentUserMessage) {
  const fallback = ROLE_PROMPTS[role] || ROLE_PROMPTS.USER;
  if (!lastIntent && !recentUserMessage) return fallback;

  const intent = lastIntent || detectIntentFromMessage(recentUserMessage, role);
  if (intent.includes('BOOK')) {
    return [
      'Show steps to avoid booking overlap',
      'How to pick alternative slots quickly?',
      'What to do if provider rejects booking?',
    ];
  }
  if (intent.includes('FIND_SERVICE')) {
    return [
      'How to shortlist providers by rating and price?',
      'Suggest a budget strategy for urgent issues',
      'What should I check before booking cheapest option?',
    ];
  }
  if (intent.includes('PROVIDER_COPY_HELPER')) {
    return [
      'Give 3 more service title options',
      'Rewrite description in simple words',
      'Add trust-focused version with guarantee line',
    ];
  }
  if (intent.includes('ADMIN_SUMMARY')) {
    return [
      'How to detect booking anomalies faster?',
      'Which KPI should I watch daily?',
      'Summarize cancellation risk signals',
    ];
  }
  return fallback;
}

function toTitleCase(value) {
  return (value || '')
    .split(/\s+/)
    .filter(Boolean)
    .map((word) => word.charAt(0).toUpperCase() + word.slice(1).toLowerCase())
    .join(' ');
}

function inferProviderServiceName(message, serviceTitle) {
  if ((serviceTitle || '').trim()) {
    return toTitleCase(serviceTitle.trim());
  }

  const normalized = normalizeMessage(message);
  if (normalized.includes('room makeover')) return 'Room Makeover';
  if (normalized.includes('clean')) return 'Home Cleaning';
  if (normalized.includes('paint')) return 'Painting';
  if (normalized.includes('plumb')) return 'Plumbing';
  if (normalized.includes('electric')) return 'Electrical';
  if (normalized.includes('ac')) return 'AC Repair';

  return 'Home Service';
}

function selectSeedIndex(message) {
  const normalized = normalizeMessage(message);
  let score = 0;
  for (let i = 0; i < normalized.length; i += 1) {
    score += normalized.charCodeAt(i);
  }
  return score % 3;
}

function createProviderOptions(serviceName, simpleTerms) {
  if (simpleTerms) {
    return {
      titles: [
        `${serviceName} | Quick and Neat Work`,
        `${serviceName} | Affordable and Reliable`,
        `${serviceName} | Fast Help for Your Home`,
      ],
      descriptions: [
        `We help make your room look fresh and clean. We come on time, explain the work clearly, and finish neatly.`,
        `Simple and budget-friendly ${serviceName.toLowerCase()} service. We listen to your needs, share clear price details, and complete the work with care.`,
        `Need a better room setup? We provide quick, friendly ${serviceName.toLowerCase()} support with clear updates and clean finishing.`,
      ],
    };
  }

  return {
    titles: [
      `${serviceName} | Fast & Reliable`,
      `Trusted ${serviceName} Service | On-Time Support`,
      `Professional ${serviceName} | Quality Results`,
    ],
    descriptions: [
      `Professional ${serviceName.toLowerCase()} service with clear pricing and on-time support. We confirm the plan before starting and keep you updated at each step.`,
      `Upgrade your space with our ${serviceName.toLowerCase()} service. We provide transparent estimates, fast response, and careful finishing for better customer satisfaction.`,
      `Customer-focused ${serviceName.toLowerCase()} service designed for smooth booking and better outcomes. Expect timely arrival, clear scope, and dependable quality.`,
    ],
  };
}

function buildProviderLocalReply({ message, serviceTitle, serviceDescription }) {
  const normalized = normalizeMessage(message);
  const asksCopyHelp = normalized.includes('improve') || normalized.includes('rewrite') || normalized.includes('title') || normalized.includes('description');

  if (!asksCopyHelp && !serviceTitle && !serviceDescription) {
    return {
      intent: 'FAQ_LOCAL',
      text: 'Paste your service title or description and I will improve it for better bookings.',
      suggestions: [
        'Improve my service title for better bookings',
        'Rewrite my service description',
      ],
      parameters: {},
    };
  }

  const simpleTerms = normalized.includes('simple') || normalized.includes('smple') || normalized.includes('easy');
  const wantsMore = normalized.includes('one more') || normalized.includes('another') || normalized.includes('more option');
  const serviceName = inferProviderServiceName(message, serviceTitle);
  const optionSet = createProviderOptions(serviceName, simpleTerms);
  const seed = wantsMore ? (selectSeedIndex(message) + 1) % 3 : selectSeedIndex(message);

  const preferredTitle = optionSet.titles[seed];
  const preferredDescription = (serviceDescription || '').trim()
    ? `${serviceDescription.trim()}\n\nSuggested rewrite: ${optionSet.descriptions[seed]}`
    : optionSet.descriptions[seed];

  return {
    intent: 'PROVIDER_COPY_HELPER_LOCAL',
    text: 'Using local fallback because backend assistant endpoint is unavailable. I created multiple options so you can choose the best one.',
    suggestions: [
      'Keep title under 70 characters',
      'Mention response time and service area',
      'Add one trust signal like guarantee or experience',
      'Ask: "give one more" for another style',
    ],
    parameters: {
      serviceDetected: serviceName,
      recommendedTitle: preferredTitle,
      recommendedDescription: preferredDescription,
      titleOption1: optionSet.titles[0],
      titleOption2: optionSet.titles[1],
      titleOption3: optionSet.titles[2],
      descriptionOption1: optionSet.descriptions[0],
      descriptionOption2: optionSet.descriptions[1],
      descriptionOption3: optionSet.descriptions[2],
    },
  };
}

function buildUserLocalReply({ message, budget }) {
  const normalized = normalizeMessage(message);
  const isCheapest = normalized.includes('cheapest') || normalized.includes('budget') || normalized.includes('lowest');
  const isBooking = normalized.includes('book') || normalized.includes('slot') || normalized.includes('time');

  if (isBooking) {
    return {
      intent: 'BOOK_GUIDANCE_LOCAL',
      text: 'Use the booking form and try nearby time slots (+/- 1 hour) if your first slot is unavailable.',
      suggestions: [
        'Open Services section and pick category/provider',
        'Choose date and time range',
        'Submit booking and verify status in My Bookings',
      ],
      parameters: {},
    };
  }

  if (isCheapest) {
    return {
      intent: 'FIND_SERVICE_LOCAL',
      text: `Backend assistant endpoint is unavailable, but you can still find budget options by sorting active services by lowest price${budget ? ` under Rs.${budget}` : ''}.`,
      suggestions: [
        'Filter by category first',
        'Compare the lowest 3 prices',
        'Pick provider with best rating and availability',
      ],
      parameters: {},
    };
  }

  return {
    intent: 'FAQ_LOCAL',
    text: 'I can help you choose service, budget options, and booking steps. Ask about your issue and urgency.',
    suggestions: ROLE_PROMPTS.USER,
    parameters: {},
  };
}

function buildAdminLocalReply() {
  return {
    intent: 'ADMIN_SUMMARY_LOCAL',
    text: 'Backend assistant endpoint is unavailable. You can still use Admin Analytics and Monitoring cards for weekly revenue and anomaly checks.',
    suggestions: [
      'Open Analytics for revenue trend',
      'Check Monitoring for recent bookings',
      'Compare pending vs completed vs cancelled',
    ],
    parameters: {},
  };
}

function buildLocalFallback(role, payload) {
  if (role === 'PROVIDER') return buildProviderLocalReply(payload);
  if (role === 'ADMIN') return buildAdminLocalReply(payload);
  return buildUserLocalReply(payload);
}

export default function AssistantChatWidget() {
  const { role } = useAuth();
  const [isOpen, setIsOpen] = useState(false);
  const [message, setMessage] = useState('');
  const [budget, setBudget] = useState('');
  const [urgency, setUrgency] = useState('NORMAL');
  const [serviceTitle, setServiceTitle] = useState('');
  const [serviceDescription, setServiceDescription] = useState('');
  const [chat, setChat] = useState([]);
  const [loading, setLoading] = useState(false);
  const [conversationContext, setConversationContext] = useState({
    lastIntent: '',
    lastUserMessage: '',
    turns: 0,
  });

  const prompts = useMemo(
    () => buildDynamicPrompts(role, conversationContext.lastIntent, conversationContext.lastUserMessage),
    [role, conversationContext.lastIntent, conversationContext.lastUserMessage],
  );

  const sendMessage = async (text) => {
    const finalMessage = (text ?? message).trim();
    if (!finalMessage || loading) return;

    const payload = {
      message: finalMessage,
      budget: budget ? Number(budget) : null,
      urgency,
      serviceTitle: role === 'PROVIDER' ? serviceTitle.trim() : null,
      serviceDescription: role === 'PROVIDER' ? serviceDescription.trim() : null,
    };

    setChat((prev) => [...prev, { type: 'user', text: finalMessage }]);
    setConversationContext((prev) => ({
      ...prev,
      lastUserMessage: finalMessage,
    }));
    setMessage('');
    setLoading(true);

    try {
      const response = await axiosClient.post('/assistant/chat', payload);
      const data = response.data;
      const responseIntent = data?.intent || detectIntentFromMessage(finalMessage, role);
      setChat((prev) => [
        ...prev,
        {
          type: 'assistant',
          text: data?.reply || 'I could not generate a reply.',
          intent: responseIntent,
          suggestions: Array.isArray(data?.suggestions) ? data.suggestions : [],
          parameters: data?.parameters || {},
        },
      ]);
      setConversationContext((prev) => ({
        ...prev,
        lastIntent: responseIntent,
        turns: prev.turns + 1,
      }));
    } catch (err) {
      const status = err?.response?.status;
      if (status === 404 || !err?.response) {
        const local = buildLocalFallback(role, payload);
        setChat((prev) => [
          ...prev,
          {
            type: 'assistant',
            text: local.text,
            intent: local.intent,
            suggestions: local.suggestions || [],
            parameters: local.parameters || {},
          },
        ]);
        setConversationContext((prev) => ({
          ...prev,
          lastIntent: local.intent,
          turns: prev.turns + 1,
        }));
      } else {
        setChat((prev) => [...prev, { type: 'assistant', text: messageFromError(err), intent: 'ERROR', suggestions: [] }]);
        setConversationContext((prev) => ({
          ...prev,
          lastIntent: 'ERROR',
          turns: prev.turns + 1,
        }));
      }
    } finally {
      setLoading(false);
    }
  };

  const clearConversation = () => {
    setChat([]);
    setMessage('');
    setConversationContext({
      lastIntent: '',
      lastUserMessage: '',
      turns: 0,
    });
  };

  return (
    <div className="assistant-chat-wrap">
      <button
        type="button"
        className="assistant-toggle"
        onClick={() => setIsOpen((prev) => !prev)}
        aria-label="Toggle assistant"
      >
        {isOpen ? 'Close Assistant' : 'Open Assistant'}
      </button>

      {isOpen && (
        <section className="assistant-panel fade-in" aria-label="Dashboard assistant">
          <header className="assistant-header">
            <h4>Dashboard Assistant</h4>
            <p className="muted-text">
              Context mode: {summarizeIntent(conversationContext.lastIntent)}
              {conversationContext.turns > 0 ? ` • ${conversationContext.turns} turn${conversationContext.turns > 1 ? 's' : ''}` : ''}
            </p>
            <div className="button-row" style={{ marginTop: 4 }}>
              <button type="button" className="btn-secondary" onClick={clearConversation}>
                Clear Chat
              </button>
            </div>
          </header>

          <div className="assistant-prompts">
            {prompts.map((prompt) => (
              <button key={prompt} type="button" className="assistant-chip" onClick={() => sendMessage(prompt)}>
                {prompt}
              </button>
            ))}
          </div>

          {role === 'USER' && (
            <div className="assistant-inline-fields">
              <input
                type="number"
                min="0"
                placeholder="Budget (optional)"
                value={budget}
                onChange={(event) => setBudget(event.target.value)}
              />
              <select value={urgency} onChange={(event) => setUrgency(event.target.value)}>
                <option value="LOW">Low urgency</option>
                <option value="NORMAL">Normal urgency</option>
                <option value="HIGH">High urgency</option>
              </select>
            </div>
          )}

          {role === 'PROVIDER' && (
            <div className="assistant-provider-fields">
              <input
                placeholder="Current service title (optional)"
                value={serviceTitle}
                onChange={(event) => setServiceTitle(event.target.value)}
              />
              <textarea
                rows={3}
                placeholder="Current service description (optional)"
                value={serviceDescription}
                onChange={(event) => setServiceDescription(event.target.value)}
              />
            </div>
          )}

          <div className="assistant-messages">
            {chat.length === 0 ? (
              <p className="muted-text">Ask a question to get started.</p>
            ) : (
              chat.map((entry, index) => (
                <article key={`${entry.type}-${index}`} className={`assistant-bubble ${entry.type}`}>
                  <p>{entry.text}</p>
                  {entry.intent && entry.type === 'assistant' && <p className="hint">Intent: {entry.intent}</p>}
                  {entry.suggestions?.length > 0 && (
                    <div className="assistant-list">
                      {entry.suggestions.map((item) => (
                        <button key={item} type="button" className="assistant-chip" onClick={() => sendMessage(item)}>
                          {item}
                        </button>
                      ))}
                    </div>
                  )}
                  {entry.parameters && Object.keys(entry.parameters).length > 0 && (
                    <div className="assistant-params">
                      {Object.entries(entry.parameters).map(([key, value]) => (
                        <p key={key}><strong>{key}:</strong> {String(value)}</p>
                      ))}
                    </div>
                  )}
                </article>
              ))
            )}
          </div>

          <div className="assistant-input-row">
            <textarea
              rows={2}
              placeholder="Ask for service suggestion, booking guidance, or description help"
              value={message}
              onChange={(event) => setMessage(event.target.value)}
              onKeyDown={(event) => {
                if (event.key === 'Enter' && !event.shiftKey) {
                  event.preventDefault();
                  sendMessage();
                }
              }}
            />
            <button type="button" onClick={() => sendMessage()} disabled={loading || !message.trim()}>
              {loading ? 'Thinking...' : 'Send'}
            </button>
          </div>
        </section>
      )}
    </div>
  );
}
