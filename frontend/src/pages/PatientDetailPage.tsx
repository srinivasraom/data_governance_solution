import React, { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import PatientForm from '../components/PatientForm';
import { patientService } from '../services/patientService';
import { getErrorMessage } from '../services/api';
import { usePolicy } from '../hooks/usePolicy';
import type { Patient, PatientUpdateRequest } from '../types/patient';

const PatientDetailPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { canViewField, maskField } = usePolicy();

  const [patient, setPatient] = useState<Patient | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [isUpdating, setIsUpdating] = useState(false);
  const [isEditing, setIsEditing] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [successMessage, setSuccessMessage] = useState<string | null>(null);

  useEffect(() => {
    const fetchPatient = async () => {
      if (!id) return;

      setIsLoading(true);
      setError(null);

      try {
        const data = await patientService.getById(id);
        setPatient(data);
      } catch (err) {
        setError(getErrorMessage(err));
      } finally {
        setIsLoading(false);
      }
    };

    fetchPatient();
  }, [id]);

  const handleUpdate = async (data: PatientUpdateRequest) => {
    if (!id) return;

    setIsUpdating(true);
    setError(null);
    setSuccessMessage(null);

    try {
      const updated = await patientService.update(id, data);
      setPatient(updated);
      setIsEditing(false);
      setSuccessMessage('Patient information updated successfully.');
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setIsUpdating(false);
    }
  };

  const displayField = (value: string | undefined, field: string): string => {
    if (!value) return '-';
    if (!canViewField('patients', field)) return maskField(value);
    return value;
  };

  if (isLoading) {
    return (
      <div className="flex justify-center items-center min-h-screen">
        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-primary-600"></div>
      </div>
    );
  }

  if (error && !patient) {
    return (
      <div className="max-w-3xl mx-auto py-8 px-4">
        <div className="rounded-md bg-red-50 p-4">
          <div className="flex">
            <div className="flex-shrink-0">
              <svg
                className="h-5 w-5 text-red-400"
                xmlns="http://www.w3.org/2000/svg"
                viewBox="0 0 20 20"
                fill="currentColor"
              >
                <path
                  fillRule="evenodd"
                  d="M10 18a8 8 0 100-16 8 8 0 000 16zM8.28 7.22a.75.75 0 00-1.06 1.06L8.94 10l-1.72 1.72a.75.75 0 101.06 1.06L10 11.06l1.72 1.72a.75.75 0 101.06-1.06L11.06 10l1.72-1.72a.75.75 0 00-1.06-1.06L10 8.94 8.28 7.22z"
                  clipRule="evenodd"
                />
              </svg>
            </div>
            <div className="ml-3">
              <h3 className="text-sm font-medium text-red-800">Error loading patient</h3>
              <p className="mt-1 text-sm text-red-700">{error}</p>
            </div>
          </div>
        </div>
        <div className="mt-4">
          <button
            onClick={() => navigate('/patients')}
            className="text-sm text-primary-600 hover:text-primary-700"
          >
            &larr; Back to patient list
          </button>
        </div>
      </div>
    );
  }

  if (!patient) {
    return null;
  }

  return (
    <div className="max-w-3xl mx-auto py-8 px-4">
      <div className="mb-6">
        <button
          onClick={() => navigate('/patients')}
          className="text-sm text-primary-600 hover:text-primary-700"
        >
          &larr; Back to patient list
        </button>
      </div>

      <div className="bg-white shadow rounded-lg overflow-hidden">
        <div className="px-6 py-4 border-b border-gray-200 flex justify-between items-center">
          <div>
            <h1 className="text-xl font-bold text-gray-900">
              {displayField(patient.fullName, 'fullName')}
            </h1>
            <p className="text-sm text-gray-500">Patient ID: {patient.patientId}</p>
          </div>
          {!isEditing && (
            <div className="flex space-x-3">
              <button
                onClick={() => navigate(`/patients/${id}/visits`)}
                className="inline-flex items-center px-4 py-2 border border-gray-300 text-sm font-medium rounded-md text-gray-700 bg-white hover:bg-gray-50 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-primary-500"
              >
                View Visits
              </button>
              <button
                onClick={() => setIsEditing(true)}
                className="inline-flex items-center px-4 py-2 border border-transparent text-sm font-medium rounded-md shadow-sm text-white bg-primary-600 hover:bg-primary-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-primary-500"
              >
                Edit Patient
              </button>
            </div>
          )}
        </div>

        {successMessage && (
          <div className="mx-6 mt-4 rounded-md bg-green-50 p-4">
            <div className="flex">
              <div className="flex-shrink-0">
                <svg
                  className="h-5 w-5 text-green-400"
                  xmlns="http://www.w3.org/2000/svg"
                  viewBox="0 0 20 20"
                  fill="currentColor"
                >
                  <path
                    fillRule="evenodd"
                    d="M10 18a8 8 0 100-16 8 8 0 000 16zm3.857-9.809a.75.75 0 00-1.214-.882l-3.483 4.79-1.88-1.88a.75.75 0 10-1.06 1.061l2.5 2.5a.75.75 0 001.137-.089l4-5.5z"
                    clipRule="evenodd"
                  />
                </svg>
              </div>
              <div className="ml-3">
                <p className="text-sm text-green-700">{successMessage}</p>
              </div>
            </div>
          </div>
        )}

        {error && (
          <div className="mx-6 mt-4 rounded-md bg-red-50 p-4">
            <div className="text-sm text-red-700">{error}</div>
          </div>
        )}

        <div className="p-6">
          {isEditing ? (
            <div>
              <h2 className="text-lg font-medium text-gray-900 mb-4">Edit Patient Information</h2>
              <PatientForm
                onSubmit={handleUpdate}
                initialValues={{
                  fullName: patient.fullName,
                  dateOfBirth: patient.dateOfBirth,
                  gender: patient.gender,
                  phone: patient.phone,
                  email: patient.email || '',
                  address: patient.address || '',
                  emergencyContactName: patient.emergencyContactName || '',
                  emergencyContactPhone: patient.emergencyContactPhone || '',
                }}
                isLoading={isUpdating}
                submitLabel="Update Patient"
              />
              <div className="mt-4">
                <button
                  type="button"
                  onClick={() => {
                    setIsEditing(false);
                    setError(null);
                  }}
                  className="text-sm text-gray-600 hover:text-gray-700"
                >
                  Cancel
                </button>
              </div>
            </div>
          ) : (
            <dl className="grid grid-cols-1 gap-x-4 gap-y-6 sm:grid-cols-2">
              <div>
                <dt className="text-sm font-medium text-gray-500">Full Name</dt>
                <dd className="mt-1 text-sm text-gray-900">
                  {displayField(patient.fullName, 'fullName')}
                </dd>
              </div>
              <div>
                <dt className="text-sm font-medium text-gray-500">Date of Birth</dt>
                <dd className="mt-1 text-sm text-gray-900">
                  {displayField(patient.dateOfBirth, 'dateOfBirth')}
                </dd>
              </div>
              <div>
                <dt className="text-sm font-medium text-gray-500">Gender</dt>
                <dd className="mt-1 text-sm text-gray-900">
                  {patient.gender ? patient.gender.replace('_', ' ').toLowerCase().replace(/^\w/, c => c.toUpperCase()) : '-'}
                </dd>
              </div>
              <div>
                <dt className="text-sm font-medium text-gray-500">Phone</dt>
                <dd className="mt-1 text-sm text-gray-900">
                  {displayField(patient.phone, 'phone')}
                </dd>
              </div>
              <div>
                <dt className="text-sm font-medium text-gray-500">Email</dt>
                <dd className="mt-1 text-sm text-gray-900">
                  {displayField(patient.email, 'email')}
                </dd>
              </div>
              <div className="sm:col-span-2">
                <dt className="text-sm font-medium text-gray-500">Address</dt>
                <dd className="mt-1 text-sm text-gray-900">
                  {displayField(patient.address, 'address')}
                </dd>
              </div>
              <div>
                <dt className="text-sm font-medium text-gray-500">Emergency Contact Name</dt>
                <dd className="mt-1 text-sm text-gray-900">
                  {displayField(patient.emergencyContactName, 'emergencyContactName')}
                </dd>
              </div>
              <div>
                <dt className="text-sm font-medium text-gray-500">Emergency Contact Phone</dt>
                <dd className="mt-1 text-sm text-gray-900">
                  {displayField(patient.emergencyContactPhone, 'emergencyContactPhone')}
                </dd>
              </div>
              <div>
                <dt className="text-sm font-medium text-gray-500">Created</dt>
                <dd className="mt-1 text-sm text-gray-900">
                  {new Date(patient.createdAt).toLocaleString()}
                </dd>
              </div>
              <div>
                <dt className="text-sm font-medium text-gray-500">Last Updated</dt>
                <dd className="mt-1 text-sm text-gray-900">
                  {new Date(patient.updatedAt).toLocaleString()}
                </dd>
              </div>
            </dl>
          )}
        </div>
      </div>
    </div>
  );
};

export default PatientDetailPage;
