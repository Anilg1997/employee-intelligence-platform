import { test } from '@playwright/test';

test.beforeEach(async ({ page }) => {
  await page.route('**/api/**', async route => {
    const path = new URL(route.request().url()).pathname;

    if (path === '/api/dashboard/summary') {
      await route.fulfill({ json: {
        totalEmployees: 1470,
        averageAge: 36.9,
        averageMonthlyIncome: 6500,
        departmentStatistics: { Sales: 446, ResearchAndDevelopment: 961, HumanResources: 63 },
        performanceDistribution: { '3': 201, '4': 226 },
        attritionDistribution: { No: 1233, Yes: 237 },
        attritionRate: 16.12
      } });
    } else if (path === '/api/employees/search') {
      await route.fulfill({ json: { content: [
        { id: 1, name: 'Aarav Sharma', department: 'Engineering', jobRole: 'Senior Engineer', status: 'Active' },
        { id: 2, name: 'Maya Patel', department: 'Human Resources', jobRole: 'HR Manager', status: 'Active' },
        { id: 3, name: 'Rohan Verma', department: 'Sales', jobRole: 'Account Executive', status: 'Active' }
      ], totalElements: 1470, totalPages: 147, number: 0, size: 10 } });
    } else if (path === '/api/employees/1') {
      await route.fulfill({ json: {
        id: 1, name: 'Aarav Sharma', age: 36, department: 'Engineering', jobRole: 'Senior Engineer',
        monthlyIncome: 128000, performanceRating: 4, education: 'Master', maritalStatus: 'Married',
        overtime: 'No', status: 'Active'
      } });
    } else if (path === '/api/ai/employees/1/risk' || path === '/api/employees/1/360') {
      await route.fulfill({ json: {
        prediction: 'LOW', probability: 0.18, riskBand: 'LOW', overallRisk: 24,
        formulaVersion: 'risk-v1', limitations: ['Decision support only']
      } });
    } else if (path === '/api/ai/employees/1/risk-summary') {
      await route.fulfill({ json: { overallRisk: 24, riskBand: 'LOW', formulaVersion: 'risk-v1',
        limitations: ['Decision support only'], components: [] } });
    } else if (path === '/api/audit/events') {
      await route.fulfill({ json: { content: [
        { id: 1, timestamp: '2026-12-22T12:30:00Z', actorSubject: 'demo-user', actorRole: 'SUPER_ADMIN',
          action: 'AGENT_TOOL_CALL', resourceType: 'agent_tool', resourceId: 'search_hr_policy',
          result: 'SUCCESS', metadata: 'tool=search_hr_policy;subject=demo-user' }
      ], totalElements: 1, totalPages: 1, number: 0, size: 100 } });
    } else if (path === '/api/ml/models') {
      await route.fulfill({ json: [
        { name: 'Attrition', version: '1.0.0', algorithm: 'Logistic regression', status: 'AVAILABLE', metrics: { accuracy: 0.84 }, limitations: ['Decision support only'] },
        { name: 'Salary', version: '1.0.0', algorithm: 'Random forest', status: 'AVAILABLE', metrics: { rmse: 1512 }, limitations: ['No calibrated interval'] }
      ] });
    } else if (path === '/8081/actuator/health' || path === '/actuator/health') {
      await route.fulfill({ json: { status: 'UP', components: { db: { status: 'UP' }, ping: { status: 'UP' } } } });
    } else if (path.includes('/actuator/metrics')) {
      await route.fulfill({ json: { names: ['http.server.requests'] } });
    } else if (path === '/api/agent/ask') {
      await route.fulfill({ json: { question: 'What evidence should HR review?', answer: 'Review the employee profile, attrition evidence, policy context, and human-approval requirements before action.' } });
    } else if (path === '/api/rag/ask') {
      await route.fulfill({ json: { question: 'How should employees request planned leave?', answer: 'Submit a leave request to the manager with advance notice. Leave approval remains subject to policy and operational coverage.', sources: [
        { source: 'leave-policy.txt', similarity: 0.92, content: 'Employees should submit planned leave requests through the standard approval process.' }
      ] } });
    } else {
      await route.fulfill({ json: {}, status: 200 });
    }
  });

  await page.route('**/api/dashboard/summary', route => route.fulfill({ json: {
    totalEmployees: 1470,
    averageAge: 36.9,
    averageMonthlyIncome: 6500,
    departmentStatistics: { Sales: 446, ResearchAndDevelopment: 961, HumanResources: 63 },
    performanceDistribution: { '3': 201, '4': 226 },
    attritionDistribution: { No: 1233, Yes: 237 },
    attritionRate: 16.12
  } }));
  await page.route('**/api/ml/models', route => route.fulfill({ json: [
    { name: 'Attrition', version: '1.0.0', algorithm: 'Logistic regression', status: 'AVAILABLE', metrics: { accuracy: 0.84 }, limitations: ['Decision support only'] },
    { name: 'Salary', version: '1.0.0', algorithm: 'Random forest', status: 'AVAILABLE', metrics: { rmse: 1512 }, limitations: ['No calibrated interval'] }
  ] }));
  await page.route('**/actuator/health', route => route.fulfill({ json: {
    status: 'UP',
    components: { db: { status: 'UP' }, ping: { status: 'UP' }, mlService: { status: 'UP' } }
  } }));
  await page.route('**/actuator/metrics', route => route.fulfill({ json: {
    names: ['http.server.requests', 'jvm.memory.used', 'rag.retrieval.count']
  } }));
});

test('captures agent platform evidence', async ({ page }) => {
  const fs = await import('node:fs');
  fs.mkdirSync('../docs/screenshots', { recursive: true });

  const screens = [
    ['/dashboard', '01-dashboard'],
    ['/employees', '02-employees'],
    ['/employees/1', '03-employee-360'],
    ['/attrition-prediction', '04-predictions'],
    ['/hr-assistant', '05-hr-assistant'],
    ['/ai-operations', '06-agent-mcp-operations'],
    ['/system-health', '07-system-health'],
    ['/audit', '08-audit']
  ] as const;

  for (const [route, name] of screens) {
    await page.goto(route);
    await page.waitForLoadState('networkidle');
    await page.screenshot({ path: `../docs/screenshots/${name}.png`, fullPage: true });
  }
});
