export const initialFormations = [
  {
    id: 1,
    title: 'Accountable Intelligence Awareness & Governance',
    category: 'AI & Data',
    numberOfDays: 1,
    status: 'PUBLISHED',
    targetPopulation: ['G0_Consultant 1st yr Newbies', 'G9_Managing'],
    description: 'Master ethical AI principles, privacy framework regulations, and LLM prompt architecture within Spoon Consulting projects.',
    mode: 'FACE_TO_FACE',
    level: 'BEGINNER',
    provider: 'INTERNAL',
    maxParticipants: 20,
    outline: '• Introduction to decision-making and cognitive biases\n• How biases silently shape strategy, projects and daily choices\n• Recognising the most common cognitive biases\n• Applying disciplined decision-making to consulting situations',
    outcomes: '• Identify common cognitive biases affecting daily decisions\n• Analyse how biases influence strategy, projects and interactions\n• Apply a structured framework to validate or challenge intuition',
    competencies: [
      { name: 'AI Driven', level: 'BASIC' },
      { name: 'Business Acumen', level: 'INTERMEDIATE' }
    ],
    modules: [
      {
        id: 1,
        title: 'Introduction to AI Ethics',
        lessons: [
          { id: 1, title: 'Overview & Slides', type: 'THEORY', duration: 30, attachments: [{ name: 'Intro_AI_Ethics.pptx', type: 'FILE', extension: 'PPTX' }] },
          { id: 2, title: 'Case Study Discussion', type: 'CASE_STUDY', duration: 45, attachments: [] }
        ]
      }
    ],
    assignedTrainerIds: [1],
    sessions: [
      { id: 1, label: 'Batch 2026-06-10', startDate: '2026-06-10', endDate: '2026-06-10', mode: 'FACE_TO_FACE', maxParticipants: 20, status: 'Completed', assignedTrainerIds: [1] }
    ]
  },
  {
    id: 2,
    title: 'Salesforce Marketing Cloud Developer Certification',
    category: 'Technical',
    numberOfDays: 3,
    status: 'DRAFT',
    targetPopulation: ['G5_Senior', 'G8_Associate Manager'],
    description: 'Deep dive into AmpScript, Data Extensions, and Journey Builder configuration for Enterprise implementations.',
    mode: 'VIRTUAL',
    level: 'ADVANCED',
    provider: 'EXTERNAL',
    maxParticipants: 15,
    outline: '• AmpScript fundamentals\n• Data Extensions design\n• Journey Builder configuration\n• Enterprise integration patterns',
    outcomes: '• Build AmpScript scripts for personalization\n• Design scalable Data Extensions\n• Configure multi-step Journeys',
    competencies: [
      { name: 'Technical Expertise', level: 'ADVANCED' }
    ],
    modules: [],
    assignedTrainerIds: [],
    sessions: []
  },
  {
    id: 3,
    title: 'Agile Project Leadership & Client Communication',
    category: 'Leadership',
    numberOfDays: 2,
    status: 'PUBLISHED',
    targetPopulation: ['G9_Managing'],
    description: 'Enhance steering committee management, conflict resolution, and agile deliverable tracking.',
    mode: 'HYBRID',
    level: 'INTERMEDIATE',
    provider: 'INTERNAL',
    maxParticipants: 25,
    outline: '• Agile & Scrum fundamentals\n• Steering committee management\n• Conflict resolution techniques\n• Deliverable tracking',
    outcomes: '• Lead steering committees effectively\n• Resolve team conflicts constructively\n• Track agile deliverables with confidence',
    competencies: [
      { name: 'Leadership', level: 'INTERMEDIATE' },
      { name: 'Project Management', level: 'ADVANCED' }
    ],
    modules: [
      {
        id: 1,
        title: 'Agile Fundamentals',
        lessons: [
          { id: 1, title: 'Scrum & Kanban Overview', type: 'THEORY', duration: 40, attachments: [{ name: 'Agile_Basics.pdf', type: 'FILE', extension: 'PDF' }] }
        ]
      }
    ],
    assignedTrainerIds: [3],
    sessions: [
      { id: 1, label: 'Batch 2026-07-05', startDate: '2026-07-05', endDate: '2026-07-06', mode: 'HYBRID', maxParticipants: 15, status: 'Planifiée', assignedTrainerIds: [3] }
    ]
  }
]
