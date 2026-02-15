import React, { useState, useEffect } from 'react';
import { complianceService } from '../services/complianceService';
import { getErrorMessage } from '../services/api';
import type { ComplianceReport } from '../types/compliance';

const ComplianceDashboardPage: React.FC = () => {
  const [report, setReport] = useState<ComplianceReport | null>(null);
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [dateRange, setDateRange] = useState({
    startDate: new Date(Date.now() - 30 * 24 * 60 * 60 * 1000).toISOString().slice(0, 16),
    endDate: new Date().toISOString().slice(0, 16),
  });

  const fetchReport = async () => {
    setIsLoading(true);
    setError(null);

    try {
      const data = await complianceService.generateReport(
        dateRange.startDate,
        dateRange.endDate
      );
      setReport(data);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setIsLoading(false);
    }
  };

  useEffect(() => {
    fetchReport();
  }, []);

  const handleGenerateReport = (e: React.FormEvent) => {
    e.preventDefault();
    fetchReport();
  };

  return (
    <div className="max-w-7xl mx-auto py-8 px-4 sm:px-6 lg:px-8">
      <div className="mb-8">
        <h1 className="text-2xl font-bold text-gray-900">Compliance Dashboard</h1>
        <p className="mt-1 text-sm text-gray-500">
          Monitor data access, policy decisions, and obligation compliance
        </p>
      </div>

      <div className="bg-white shadow rounded-lg p-6 mb-8">
        <form onSubmit={handleGenerateReport} className="flex items-end gap-4">
          <div>
            <label htmlFor="startDate" className="block text-sm font-medium text-gray-700">
              Start Date
            </label>
            <input
              type="datetime-local"
              id="startDate"
              value={dateRange.startDate}
              onChange={(e) => setDateRange({ ...dateRange, startDate: e.target.value })}
              className="mt-1 block rounded-md border-gray-300 shadow-sm focus:border-primary-500 focus:ring-primary-500 sm:text-sm"
            />
          </div>
          <div>
            <label htmlFor="endDate" className="block text-sm font-medium text-gray-700">
              End Date
            </label>
            <input
              type="datetime-local"
              id="endDate"
              value={dateRange.endDate}
              onChange={(e) => setDateRange({ ...dateRange, endDate: e.target.value })}
              className="mt-1 block rounded-md border-gray-300 shadow-sm focus:border-primary-500 focus:ring-primary-500 sm:text-sm"
            />
          </div>
          <button
            type="submit"
            disabled={isLoading}
            className="inline-flex items-center px-4 py-2 border border-transparent text-sm font-medium rounded-md shadow-sm text-white bg-primary-600 hover:bg-primary-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-primary-500 disabled:opacity-50"
          >
            {isLoading ? 'Generating...' : 'Generate Report'}
          </button>
        </form>
      </div>

      {error && (
        <div className="mb-6 rounded-md bg-red-50 p-4">
          <div className="text-sm text-red-700">{error}</div>
        </div>
      )}

      {isLoading && !report && (
        <div className="flex justify-center items-center py-12">
          <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-primary-600"></div>
        </div>
      )}

      {report && (
        <div className="space-y-8">
          <div className="bg-white shadow rounded-lg p-6">
            <div className="flex justify-between items-center mb-4">
              <h2 className="text-lg font-medium text-gray-900">Report Summary</h2>
              <span className="text-sm text-gray-500">
                Generated: {new Date(report.generatedAt).toLocaleString()}
              </span>
            </div>
            <p className="text-sm text-gray-600">Period: {report.reportPeriod}</p>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            <div className="bg-white shadow rounded-lg p-6">
              <h3 className="text-lg font-medium text-gray-900 mb-4">Audit Summary</h3>
              <dl className="space-y-2">
                <div className="flex justify-between">
                  <dt className="text-sm text-gray-500">Total Audit Logs</dt>
                  <dd className="text-sm font-medium text-gray-900">
                    {report.auditSummary.totalAuditLogs}
                  </dd>
                </div>
                <div className="flex justify-between">
                  <dt className="text-sm text-gray-500">PHI Access Count</dt>
                  <dd className="text-sm font-medium text-gray-900">
                    {report.auditSummary.phiAccessCount}
                  </dd>
                </div>
              </dl>
              {Object.keys(report.auditSummary.actionCounts || {}).length > 0 && (
                <div className="mt-4">
                  <h4 className="text-sm font-medium text-gray-700 mb-2">Actions</h4>
                  <ul className="space-y-1">
                    {Object.entries(report.auditSummary.actionCounts).map(([action, count]) => (
                      <li key={action} className="flex justify-between text-sm">
                        <span className="text-gray-500">{action}</span>
                        <span className="text-gray-900">{count}</span>
                      </li>
                    ))}
                  </ul>
                </div>
              )}
            </div>

            <div className="bg-white shadow rounded-lg p-6">
              <h3 className="text-lg font-medium text-gray-900 mb-4">Policy Decisions</h3>
              <dl className="space-y-2">
                <div className="flex justify-between">
                  <dt className="text-sm text-gray-500">Total Decisions</dt>
                  <dd className="text-sm font-medium text-gray-900">
                    {report.policyDecisionSummary.totalDecisions}
                  </dd>
                </div>
                <div className="flex justify-between">
                  <dt className="text-sm text-gray-500">Allowed</dt>
                  <dd className="text-sm font-medium text-green-600">
                    {report.policyDecisionSummary.allowedDecisions}
                  </dd>
                </div>
                <div className="flex justify-between">
                  <dt className="text-sm text-gray-500">Denied</dt>
                  <dd className="text-sm font-medium text-red-600">
                    {report.policyDecisionSummary.deniedDecisions}
                  </dd>
                </div>
              </dl>
              {Object.keys(report.policyDecisionSummary.decisionsByDataset || {}).length > 0 && (
                <div className="mt-4">
                  <h4 className="text-sm font-medium text-gray-700 mb-2">By Dataset</h4>
                  <ul className="space-y-1">
                    {Object.entries(report.policyDecisionSummary.decisionsByDataset).map(
                      ([dataset, count]) => (
                        <li key={dataset} className="flex justify-between text-sm">
                          <span className="text-gray-500">{dataset}</span>
                          <span className="text-gray-900">{count}</span>
                        </li>
                      )
                    )}
                  </ul>
                </div>
              )}
            </div>

            <div className="bg-white shadow rounded-lg p-6">
              <h3 className="text-lg font-medium text-gray-900 mb-4">Obligations</h3>
              <dl className="space-y-2">
                <div className="flex justify-between">
                  <dt className="text-sm text-gray-500">Total Obligations</dt>
                  <dd className="text-sm font-medium text-gray-900">
                    {report.obligationSummary.totalObligations}
                  </dd>
                </div>
              </dl>
              {Object.keys(report.obligationSummary.obligationsByType || {}).length > 0 && (
                <div className="mt-4">
                  <h4 className="text-sm font-medium text-gray-700 mb-2">By Type</h4>
                  <ul className="space-y-1">
                    {Object.entries(report.obligationSummary.obligationsByType).map(
                      ([type, count]) => (
                        <li key={type} className="flex justify-between text-sm">
                          <span className="text-gray-500">{type}</span>
                          <span className="text-gray-900">{count}</span>
                        </li>
                      )
                    )}
                  </ul>
                </div>
              )}
              {Object.keys(report.obligationSummary.obligationsByStatus || {}).length > 0 && (
                <div className="mt-4">
                  <h4 className="text-sm font-medium text-gray-700 mb-2">By Status</h4>
                  <ul className="space-y-1">
                    {Object.entries(report.obligationSummary.obligationsByStatus).map(
                      ([status, count]) => (
                        <li key={status} className="flex justify-between text-sm">
                          <span className="text-gray-500">{status}</span>
                          <span className="text-gray-900">{count}</span>
                        </li>
                      )
                    )}
                  </ul>
                </div>
              )}
            </div>
          </div>

          {report.emergencyAccessRecords.length > 0 && (
            <div className="bg-white shadow rounded-lg p-6">
              <h3 className="text-lg font-medium text-gray-900 mb-4">Emergency Access Records</h3>
              <div className="overflow-x-auto">
                <table className="min-w-full divide-y divide-gray-300">
                  <thead>
                    <tr>
                      <th className="px-3 py-3.5 text-left text-sm font-semibold text-gray-900">
                        Visit ID
                      </th>
                      <th className="px-3 py-3.5 text-left text-sm font-semibold text-gray-900">
                        User
                      </th>
                      <th className="px-3 py-3.5 text-left text-sm font-semibold text-gray-900">
                        Access Time
                      </th>
                      <th className="px-3 py-3.5 text-left text-sm font-semibold text-gray-900">
                        Justification
                      </th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-200">
                    {report.emergencyAccessRecords.map((record) => (
                      <tr key={record.visitId}>
                        <td className="whitespace-nowrap px-3 py-4 text-sm text-gray-500">
                          {record.visitId}
                        </td>
                        <td className="whitespace-nowrap px-3 py-4 text-sm text-gray-500">
                          {record.username}
                        </td>
                        <td className="whitespace-nowrap px-3 py-4 text-sm text-gray-500">
                          {new Date(record.accessTime).toLocaleString()}
                        </td>
                        <td className="px-3 py-4 text-sm text-gray-500 max-w-md truncate">
                          {record.justification}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {report.topDataAccessPatterns.length > 0 && (
            <div className="bg-white shadow rounded-lg p-6">
              <h3 className="text-lg font-medium text-gray-900 mb-4">Top Data Access Patterns</h3>
              <div className="overflow-x-auto">
                <table className="min-w-full divide-y divide-gray-300">
                  <thead>
                    <tr>
                      <th className="px-3 py-3.5 text-left text-sm font-semibold text-gray-900">
                        Resource Type
                      </th>
                      <th className="px-3 py-3.5 text-left text-sm font-semibold text-gray-900">
                        Action
                      </th>
                      <th className="px-3 py-3.5 text-left text-sm font-semibold text-gray-900">
                        Count
                      </th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-200">
                    {report.topDataAccessPatterns.map((pattern, index) => (
                      <tr key={index}>
                        <td className="whitespace-nowrap px-3 py-4 text-sm text-gray-500">
                          {pattern.resourceType}
                        </td>
                        <td className="whitespace-nowrap px-3 py-4 text-sm text-gray-500">
                          {pattern.action}
                        </td>
                        <td className="whitespace-nowrap px-3 py-4 text-sm text-gray-900 font-medium">
                          {pattern.count}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </div>
      )}
    </div>
  );
};

export default ComplianceDashboardPage;
