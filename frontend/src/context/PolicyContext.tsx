import React, { createContext, useContext, useState, useCallback } from 'react';
import type { Role } from '../types/auth';

export type Purpose = 'REGISTRATION' | 'TREATMENT' | 'BILLING' | 'AUDIT' | 'EMERGENCY';

interface PolicyState {
  currentPurpose: Purpose;
  visibleFields: string[];
  allowedActions: string[];
}

interface PolicyContextType extends PolicyState {
  setPurpose: (purpose: Purpose) => void;
  canPerformAction: (action: string) => boolean;
  isFieldVisible: (fieldName: string) => boolean;
  canViewField: (resource: string, fieldName: string) => boolean;
  maskField: (value: string) => string;
  requiresJustification: () => boolean;
}

const PolicyContext = createContext<PolicyContextType | undefined>(undefined);

export const usePolicy = () => {
  const context = useContext(PolicyContext);
  if (!context) {
    throw new Error('usePolicy must be used within a PolicyProvider');
  }
  return context;
};

// Client-side policy rules (mirroring OPA policies)
const PURPOSE_PERMISSIONS: Record<Purpose, { actions: string[]; fields: string[] }> = {
  REGISTRATION: {
    actions: ['CREATE', 'READ', 'UPDATE'],
    fields: ['*'],
  },
  TREATMENT: {
    actions: ['READ', 'UPDATE'],
    fields: ['*'],
  },
  BILLING: {
    actions: ['READ'],
    fields: ['patientId', 'fullName', 'address', 'email'],
  },
  AUDIT: {
    actions: ['READ'],
    fields: ['*'],
  },
  EMERGENCY: {
    actions: ['CREATE', 'READ', 'UPDATE', 'DELETE'],
    fields: ['*'],
  },
};

interface PolicyProviderProps {
  children: React.ReactNode;
}

export const PolicyProvider: React.FC<PolicyProviderProps> = ({ children }) => {
  const [currentPurpose, setCurrentPurpose] = useState<Purpose>('REGISTRATION');

  const setPurpose = useCallback((purpose: Purpose) => {
    setCurrentPurpose(purpose);
    sessionStorage.setItem('accessPurpose', purpose);
  }, []);

  const canPerformAction = useCallback(
    (action: string): boolean => {
      const permissions = PURPOSE_PERMISSIONS[currentPurpose];
      return permissions.actions.includes(action) || permissions.actions.includes('*');
    },
    [currentPurpose]
  );

  const isFieldVisible = useCallback(
    (fieldName: string): boolean => {
      const permissions = PURPOSE_PERMISSIONS[currentPurpose];
      return permissions.fields.includes(fieldName) || permissions.fields.includes('*');
    },
    [currentPurpose]
  );

  const requiresJustification = useCallback((): boolean => {
    return currentPurpose === 'EMERGENCY';
  }, [currentPurpose]);

  const canViewField = useCallback(
    (resource: string, fieldName: string): boolean => {
      const permissions = PURPOSE_PERMISSIONS[currentPurpose];
      return permissions.fields.includes(fieldName) || permissions.fields.includes('*');
    },
    [currentPurpose]
  );

  const maskField = useCallback((value: string): string => {
    if (!value) return '';
    if (value.length <= 4) return '****';
    return value.substring(0, 2) + '****' + value.substring(value.length - 2);
  }, []);

  const visibleFields = PURPOSE_PERMISSIONS[currentPurpose].fields;
  const allowedActions = PURPOSE_PERMISSIONS[currentPurpose].actions;

  const value: PolicyContextType = {
    currentPurpose,
    visibleFields,
    allowedActions,
    setPurpose,
    canPerformAction,
    isFieldVisible,
    canViewField,
    maskField,
    requiresJustification,
  };

  return <PolicyContext.Provider value={value}>{children}</PolicyContext.Provider>;
};

export default PolicyContext;
